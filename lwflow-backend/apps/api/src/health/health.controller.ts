import { Controller, Get, Inject } from '@nestjs/common';
import { ApiTags, ApiOperation } from '@nestjs/swagger';
import { Public } from '../decorators/auth.decorators';
import { loadAppConfig } from '../config/env.config';
import { DataStoreService } from '../database/store.service';

@ApiTags('Health')
@Controller('health')
export class HealthController {
  constructor(@Inject(DataStoreService) private readonly store: DataStoreService) {}

  @Public()
  @Get()
  @ApiOperation({ summary: 'Liveness probe' })
  getHealth() {
    const cfg = loadAppConfig();
    return {
      status: 'ok',
      service: cfg.OTEL_SERVICE_NAME,
      storageBackend: cfg.STORAGE_BACKEND,
      timestamp: new Date().toISOString(),
    };
  }

  @Public()
  @Get('ready')
  @ApiOperation({ summary: 'Readiness & infrastructure dependency probe' })
  getReadiness() {
    const cfg = loadAppConfig();
    return {
      status: 'ready',
      dependencies: {
        storage: cfg.STORAGE_BACKEND === 'postgres' ? 'postgresql_configured' : 'memory_store_active',
        redis: cfg.REDIS_URL ? 'configured_external' : 'not_configured',
        temporal: cfg.TEMPORAL_ADDRESS ? 'configured_external' : 'not_configured',
        objectStorage: cfg.S3_ENDPOINT ? 'configured_external' : 'not_configured',
      },
      metrics: {
        users: this.store.users.size,
        workspaces: this.store.workspaces.size,
        workflows: this.store.workflows.size,
        executions: this.store.executions.size,
      },
    };
  }
}
