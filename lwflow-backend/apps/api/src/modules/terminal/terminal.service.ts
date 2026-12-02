import { BadRequestException, ForbiddenException, Inject, Injectable, NotFoundException } from '@nestjs/common';
import { execFile } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { promisify } from 'node:util';
import { redactSecrets } from '@lwflow/security';
import { DataStoreService } from '../../database/store.service';
import { AiService } from '../ai/ai.service';

const execFileAsync = promisify(execFile);

const ALLOWED_COMMANDS = new Set([
  'pwd',
  'ls',
  'cat',
  'head',
  'tail',
  'mkdir',
  'touch',
  'rm',
  'cp',
  'mv',
  'echo',
  'grep',
  'find',
  'wc',
  'whoami',
  'uname',
  'date',
  'env',
  'node',
  'npm',
  'npx',
  'python3',
  'git',
]);

const MAX_OUTPUT_BYTES = 64 * 1024;
const MAX_FILE_BYTES = 512 * 1024;

export interface TerminalExecResult {
  command: string;
  cwd: string;
  exitCode: number;
  stdout: string;
  stderr: string;
  durationMs: number;
}

@Injectable()
export class TerminalService {
  constructor(
    @Inject(DataStoreService) private readonly store: DataStoreService,
    @Inject(AiService) private readonly aiService: AiService,
  ) {}

  private getSandboxRoot(workspaceId: string): string {
    const safeWs = workspaceId.replace(/[^a-zA-Z0-9_-]/g, '_');
    const baseRoot = path.resolve(process.env.TERMINAL_SANDBOX_ROOT || '/tmp/lwflow-sandboxes');
    const wsRoot = path.resolve(baseRoot, safeWs);
    if (!fs.existsSync(wsRoot)) {
      fs.mkdirSync(wsRoot, { recursive: true });
    }
    return fs.realpathSync(wsRoot);
  }

  private resolveSafePath(workspaceRoot: string, rawRelativePath: string | undefined): { absolute: string; relative: string } {
    const cleaned = (rawRelativePath ?? '.').replace(/\0/g, '').trim() || '.';
    if (path.isAbsolute(cleaned)) {
      throw new ForbiddenException('Absolute paths outside the workspace sandbox are not permitted.');
    }
    const candidate = path.resolve(workspaceRoot, cleaned);
    const rel = path.relative(workspaceRoot, candidate);
    if (rel === '..' || rel.startsWith(`..${path.sep}`) || path.isAbsolute(rel)) {
      throw new ForbiddenException('Path traversal outside the workspace sandbox is forbidden.');
    }
    if (fs.existsSync(candidate)) {
      const stat = fs.lstatSync(candidate);
      if (stat.isSymbolicLink()) {
        const realTarget = fs.realpathSync(candidate);
        const targetRel = path.relative(workspaceRoot, realTarget);
        if (targetRel === '..' || targetRel.startsWith(`..${path.sep}`)) {
          throw new ForbiddenException('Symlink points outside workspace sandbox.');
        }
      }
    }
    return { absolute: candidate, relative: rel || '.' };
  }

  private validateCommandArgs(workspaceRoot: string, cwd: string, argv: string[]) {
    for (let i = 1; i < argv.length; i++) {
      const token = argv[i];
      if (!token || token.startsWith('-')) continue;
      if (token.startsWith('/') || token.startsWith('~') || token.includes('..')) {
        const candidate = path.resolve(cwd, token);
        const rel = path.relative(workspaceRoot, candidate);
        if (rel === '..' || rel.startsWith(`..${path.sep}`) || path.isAbsolute(rel)) {
          throw new ForbiddenException(`Argument "${token}" escapes the workspace sandbox.`);
        }
      }
    }
  }

  private tokenizeCommand(raw: string): string[] {
    if (raw.includes('\n') || raw.includes('\r') || raw.includes('\0')) {
      throw new BadRequestException('Multiline or null-byte control characters are blocked.');
    }
    if (/[;&|`$<>]/.test(raw)) {
      throw new BadRequestException('Shell chaining/redirection operators (;, &, |, `, $, <, >) are blocked in sandbox mode. Run one command per invocation.');
    }
    const tokens: string[] = [];
    let current = '';
    let quote: '"' | "'" | null = null;
    for (let i = 0; i < raw.length; i++) {
      const ch = raw[i];
      if (quote) {
        if (ch === quote) {
          quote = null;
        } else {
          current += ch;
        }
      } else if (ch === '"' || ch === "'") {
        quote = ch;
      } else if (/\s/.test(ch)) {
        if (current.length > 0) {
          tokens.push(current);
          current = '';
        }
      } else {
        current += ch;
      }
    }
    if (quote !== null) throw new BadRequestException('Unterminated quote in command.');
    if (current.length > 0) tokens.push(current);
    return tokens;
  }

  private sanitizedEnv(workspaceRoot: string, cwd: string): NodeJS.ProcessEnv {
    return {
      PATH: process.env.PATH || '/usr/local/bin:/usr/bin:/bin',
      HOME: workspaceRoot,
      PWD: cwd,
      LANG: 'en_US.UTF-8',
      NODE_ENV: 'sandbox',
      GIT_TERMINAL_PROMPT: '0',
    };
  }

  async getInfo(workspaceId: string) {
    const root = this.getSandboxRoot(workspaceId);
    const hasGit = fs.existsSync(path.join(root, '.git'));
    let branch = '';
    if (hasGit) {
      const branchRes = await this.safeExecFile('git', ['rev-parse', '--abbrev-ref', 'HEAD'], root, root, 4000);
      if (branchRes.exitCode === 0) branch = branchRes.stdout.trim();
    }
    return {
      workspaceId,
      sandboxRootRelative: '.',
      gitInitialized: hasGit,
      gitBranch: branch || null,
      allowedCommands: Array.from(ALLOWED_COMMANDS),
      platform: process.platform,
      nodeVersion: process.version,
    };
  }

  async executeCommand(input: {
    workspaceId: string;
    actorUserId: string;
    command: string;
    cwd?: string;
    timeoutMs?: number;
  }): Promise<TerminalExecResult> {
    const root = this.getSandboxRoot(input.workspaceId);
    const resolvedCwd = this.resolveSafePath(root, input.cwd);
    if (!fs.existsSync(resolvedCwd.absolute) || !fs.statSync(resolvedCwd.absolute).isDirectory()) {
      throw new BadRequestException(`Working directory "${resolvedCwd.relative}" does not exist inside sandbox.`);
    }

    const argv = this.tokenizeCommand(input.command.trim());
    if (argv.length === 0) throw new BadRequestException('Command cannot be empty.');
    const bin = argv[0];
    if (!ALLOWED_COMMANDS.has(bin)) {
      throw new ForbiddenException(
        `Command "${bin}" is not in the workspace sandbox allowlist. Allowed: ${Array.from(ALLOWED_COMMANDS).join(', ')}`,
      );
    }

    this.validateCommandArgs(root, resolvedCwd.absolute, argv);
    const timeoutMs = Math.min(25_000, Math.max(1000, input.timeoutMs ?? 10_000));

    let result: TerminalExecResult;
    if (bin === 'pwd') {
      result = {
        command: input.command.trim(),
        cwd: resolvedCwd.relative,
        exitCode: 0,
        stdout: `/workspace${resolvedCwd.relative === '.' ? '' : '/' + resolvedCwd.relative}\n`,
        stderr: '',
        durationMs: 1,
      };
    } else if (bin === 'env') {
      const env = this.sanitizedEnv(root, resolvedCwd.relative);
      result = {
        command: input.command.trim(),
        cwd: resolvedCwd.relative,
        exitCode: 0,
        stdout: Object.entries(env).map(([k, v]) => `${k}=${k === 'HOME' ? '/workspace' : v}`).join('\n') + '\n',
        stderr: '',
        durationMs: 1,
      };
    } else {
      const rawRes = await this.safeExecFile(bin, argv.slice(1), root, resolvedCwd.absolute, timeoutMs);
      result = {
        command: input.command.trim(),
        cwd: resolvedCwd.relative,
        ...rawRes,
      };
    }

    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: 'terminal.command_executed',
      resourceType: 'terminal',
      resourceId: input.workspaceId,
      metadata: {
        binary: bin,
        cwd: resolvedCwd.relative,
        exitCode: result.exitCode,
        durationMs: result.durationMs,
      },
    });
    return result;
  }

  listFiles(workspaceId: string, relDir?: string) {
    const root = this.getSandboxRoot(workspaceId);
    const resolved = this.resolveSafePath(root, relDir);
    if (!fs.existsSync(resolved.absolute)) {
      throw new NotFoundException('Directory not found inside sandbox.');
    }
    const entries = fs.readdirSync(resolved.absolute, { withFileTypes: true })
      .filter((e) => e.name !== '.git')
      .map((entry) => {
        const entryPath = path.join(resolved.absolute, entry.name);
        const stat = fs.statSync(entryPath);
        const relativePath = path.relative(root, entryPath).split(path.sep).join('/');
        return {
          name: entry.name,
          path: relativePath,
          isDirectory: entry.isDirectory(),
          sizeBytes: entry.isDirectory() ? 0 : stat.size,
          updatedAt: stat.mtime.toISOString(),
        };
      })
      .sort((a, b) => Number(b.isDirectory) - Number(a.isDirectory) || a.name.localeCompare(b.name));

    return {
      path: resolved.relative,
      entries,
    };
  }

  readFile(workspaceId: string, relFile: string) {
    const root = this.getSandboxRoot(workspaceId);
    const resolved = this.resolveSafePath(root, relFile);
    if (!fs.existsSync(resolved.absolute) || fs.statSync(resolved.absolute).isDirectory()) {
      throw new NotFoundException('File not found inside sandbox.');
    }
    const stat = fs.statSync(resolved.absolute);
    if (stat.size > MAX_FILE_BYTES) {
      throw new BadRequestException(`File exceeds ${MAX_FILE_BYTES} bytes preview limit.`);
    }
    const content = fs.readFileSync(resolved.absolute, 'utf8');
    return {
      path: resolved.relative,
      sizeBytes: stat.size,
      content,
    };
  }

  writeFile(workspaceId: string, actorUserId: string, relFile: string, content: string) {
    if (Buffer.byteLength(content, 'utf8') > MAX_FILE_BYTES) {
      throw new BadRequestException(`File exceeds ${MAX_FILE_BYTES} bytes limit.`);
    }
    const root = this.getSandboxRoot(workspaceId);
    const resolved = this.resolveSafePath(root, relFile);
    fs.mkdirSync(path.dirname(resolved.absolute), { recursive: true });
    fs.writeFileSync(resolved.absolute, content, 'utf8');
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'terminal.file_written',
      resourceType: 'terminal_file',
      resourceId: resolved.relative,
      metadata: { sizeBytes: Buffer.byteLength(content, 'utf8') },
    });
    return {
      path: resolved.relative,
      sizeBytes: Buffer.byteLength(content, 'utf8'),
      saved: true,
    };
  }

  deleteFile(workspaceId: string, actorUserId: string, relFile: string) {
    const root = this.getSandboxRoot(workspaceId);
    const resolved = this.resolveSafePath(root, relFile);
    if (resolved.relative === '.' || resolved.relative === '') {
      throw new ForbiddenException('Cannot delete workspace root.');
    }
    if (!fs.existsSync(resolved.absolute)) {
      throw new NotFoundException('Target path does not exist.');
    }
    fs.rmSync(resolved.absolute, { recursive: true, force: false });
    this.store.recordAudit({
      workspaceId,
      actorUserId,
      action: 'terminal.file_deleted',
      resourceType: 'terminal_file',
      resourceId: resolved.relative,
      metadata: {},
    });
    return { deleted: true, path: resolved.relative };
  }

  async runGitAction(input: {
    workspaceId: string;
    actorUserId: string;
    action: 'init' | 'status' | 'diff' | 'log' | 'branch' | 'add' | 'commit' | 'checkout';
    message?: string;
    branch?: string;
    files?: string[];
  }) {
    const root = this.getSandboxRoot(input.workspaceId);
    let args: string[];
    switch (input.action) {
      case 'init':
        args = ['init'];
        break;
      case 'status':
        args = ['status', '--short', '--branch'];
        break;
      case 'diff':
        args = ['diff', '--stat'];
        break;
      case 'log':
        args = ['log', '-n', '15', '--oneline'];
        break;
      case 'branch':
        args = ['branch', '-a'];
        break;
      case 'add': {
        const safeFiles = (input.files && input.files.length > 0 ? input.files : ['.']).map((f) =>
          f === '.' ? '.' : this.resolveSafePath(root, f).relative,
        );
        args = ['add', ...safeFiles];
        break;
      }
      case 'commit': {
        const msg = (input.message || '').trim();
        if (!msg) throw new BadRequestException('Commit message is required.');
        args = ['-c', 'user.name=LWflow Operator', '-c', 'user.email=operator@lwflow.local', 'commit', '-m', msg];
        break;
      }
      case 'checkout': {
        const br = (input.branch || '').trim();
        if (!br || !/^[a-zA-Z0-9._/-]+$/.test(br) || br.startsWith('-')) {
          throw new BadRequestException('Invalid git branch name.');
        }
        args = ['checkout', br];
        break;
      }
    }

    const res = await this.safeExecFile('git', args, root, root, 10_000);
    this.store.recordAudit({
      workspaceId: input.workspaceId,
      actorUserId: input.actorUserId,
      action: `terminal.git_${input.action}`,
      resourceType: 'terminal_git',
      resourceId: input.workspaceId,
      metadata: { exitCode: res.exitCode },
    });
    return {
      action: input.action,
      ...res,
    };
  }

  async aiAssist(input: {
    workspaceId: string;
    goal: string;
    recentOutput?: string;
    cwd?: string;
  }) {
    const models = this.aiService.listAvailableModels(input.workspaceId);
    const ready = models.find((m) => m.configured && m.providerKey !== 'ollama');
    if (ready) {
      try {
        const res = await this.aiService.runCompletion({
          workspaceId: input.workspaceId,
          feature: 'terminal_ai_assist',
          providerKey: ready.providerKey,
          modelKey: ready.modelKey,
          jsonMode: true,
          temperature: 0.2,
          systemPrompt:
            'You are LWflow Terminal Assistant for an isolated Linux workspace sandbox (node, python3, git, ls, cat, grep, find, mkdir, npm). Return JSON { "suggestedCommand": string, "explanation": string, "safetyNote": string }. Never suggest rm -rf / or shell injection operators.',
          prompt: `Goal: ${input.goal}\nCWD: ${input.cwd || '.'}\nRecent terminal output:\n${(input.recentOutput || '').slice(0, 2000)}`,
        });
        const parsed = JSON.parse(res.text) as Record<string, unknown>;
        return {
          suggestedCommand: String(parsed.suggestedCommand || ''),
          explanation: String(parsed.explanation || ''),
          safetyNote: String(parsed.safetyNote || 'Review command before executing in sandbox.'),
          source: 'ai_gateway',
          modelUsed: ready.modelKey,
        };
      } catch {
        // Fall through cleanly
      }
    }

    const g = input.goal.toLowerCase();
    const suggested = g.includes('git')
      ? 'git status --short --branch'
      : g.includes('python')
        ? 'python3 --version'
        : g.includes('node')
          ? 'node -v'
          : 'ls -la';
    return {
      suggestedCommand: suggested,
      explanation: `No live AI model key configured on backend; suggested sandbox command "${suggested}".`,
      safetyNote: 'Configure Gemini/OpenAI/Anthropic key in AI Models or backend env to enable full AI command synthesis.',
      source: 'deterministic_fallback',
      modelUsed: 'none',
    };
  }

  private async safeExecFile(
    binary: string,
    args: string[],
    workspaceRoot: string,
    cwd: string,
    timeoutMs: number,
  ): Promise<Omit<TerminalExecResult, 'command' | 'cwd'>> {
    const started = Date.now();
    try {
      const { stdout, stderr } = await execFileAsync(binary, args, {
        cwd,
        timeout: timeoutMs,
        maxBuffer: MAX_OUTPUT_BYTES,
        env: this.sanitizedEnv(workspaceRoot, path.relative(workspaceRoot, cwd) || '.'),
        shell: false,
      });
      return {
        exitCode: 0,
        stdout: redactSecrets(stdout).slice(0, MAX_OUTPUT_BYTES),
        stderr: redactSecrets(stderr).slice(0, MAX_OUTPUT_BYTES),
        durationMs: Math.max(1, Date.now() - started),
      };
    } catch (err: unknown) {
      const e = err as { code?: number | string; stdout?: string; stderr?: string; message?: string };
      return {
        exitCode: typeof e.code === 'number' ? e.code : 1,
        stdout: redactSecrets(e.stdout ?? '').slice(0, MAX_OUTPUT_BYTES),
        stderr: redactSecrets(e.stderr || e.message || 'Command failed').slice(0, MAX_OUTPUT_BYTES),
        durationMs: Math.max(1, Date.now() - started),
      };
    }
  }
}
