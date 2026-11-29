import { Controller, Get, Post, Body, Param, Query, Req, UseGuards, NotFoundException, Inject } from '@nestjs/common';
import { ApiTags, ApiBearerAuth, ApiOperation } from '@nestjs/swagger';
import type { Request } from 'express';
import { z } from 'zod';
import { defaultNodeRegistry } from '@lwflow/node-sdk';
import { NodeTestSchema } from '@lwflow/shared-schemas';
import { createId } from '@lwflow/utilities';
import { ZodValidationPipe } from '../../common/http.common';
import { Public, RequirePermissions } from '../../decorators/auth.decorators';
import { WorkspaceRbacGuard } from '../../guards/security.guards';
import { CredentialsService } from '../credentials/credentials.service';

@ApiTags('Node Registry & Testing')
@Controller('nodes')
export class NodesController {
  @Public()
  @Get()
  @ApiOperation({ summary: 'List all registered nodes across all 40 categories' })
  list(@Query('category') category?: string) {
    const all = defaultNodeRegistry.listAll().map(({ handler: _h, ...meta }) => meta);
    return category ? all.filter((n) => n.category === category) : all;
  }

  @Public()
  @Get('categories')
  @ApiOperation({ summary: 'List all 40 node categories with registered node counts' })
  categories() {
    return defaultNodeRegistry.listCategories().map((c) => ({
      ...c,
      nodes: c.nodes.map(({ handler: _h, ...meta }) => meta),
    }));
  }

  @Public()
  @Get(':nodeType')
  @ApiOperation({ summary: 'Get node schema, ports, defaults, permissions, and help metadata' })
  getNode(@Param('nodeType') nodeType: string) {
    const desc = defaultNodeRegistry.get(nodeType);
    if (!desc) throw new NotFoundException(`Node "${nodeType}" not found in registry.`);
    const { handler: _h, ...meta } = desc;
    return meta;
  }
}

@ApiTags('Node Registry & Testing')
@ApiBearerAuth()
@Controller('node-tests')
@UseGuards(WorkspaceRbacGuard)
export class NodeTestsController {
  constructor(@Inject(CredentialsService) private readonly credentials: CredentialsService) {}

  @Post()
  @RequirePermissions('workflow:execute')
  @ApiOperation({ summary: 'Execute a single registered node in isolated test mode' })
  async runNodeTest(
    @Req() req: Request & { workspaceId: string },
    @Body(new ZodValidationPipe(NodeTestSchema)) body: z.infer<typeof NodeTestSchema>,
  ) {
    const desc = defaultNodeRegistry.get(body.nodeType);
    if (!desc) throw new NotFoundException(`Node type "${body.nodeType}" is not registered.`);
    if (!desc.handler) {
      return {
        tested: false,
        nodeType: body.nodeType,
        reason: 'This catalog node does not have an implemented runtime handler yet.',
      };
    }

    const secrets = body.credentialId
      ? this.credentials.resolveSecretForWorker(req.workspaceId, body.credentialId)
      : {};

    const outcome = await desc.handler({
      workspaceId: req.workspaceId,
      executionId: createId('nodetest'),
      nodeId: 'test_node',
      config: body.config,
      input: body.inputPayload,
      resolvedSecrets: secrets,
    });

    return {
      tested: true,
      nodeType: body.nodeType,
      ...outcome,
    };
  }
}
