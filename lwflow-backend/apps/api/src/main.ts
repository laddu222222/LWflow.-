import 'reflect-metadata';
import express from 'express';
import helmet from 'helmet';
import { NestFactory } from '@nestjs/core';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import type { INestApplication } from '@nestjs/common';
import { AppModule } from './app.module';
import { loadAppConfig } from './config/env.config';

export async function configureLwflowApp(app: INestApplication): Promise<void> {
  const cfg = loadAppConfig();

  app.use(helmet());
  app.use(
    express.json({
      limit: '10mb',
      verify: (req, _res, buf) => {
        (req as express.Request & { rawBodyText?: string }).rawBodyText = buf.toString('utf8');
      },
    }),
  );

  app.enableCors({
    origin: (origin, callback) => {
      if (!origin) return callback(null, true); // Native Android clients send no browser Origin
      if (cfg.corsOrigins.includes(origin)) return callback(null, true);
      return callback(new Error(`Origin ${origin} denied by CORS policy.`));
    },
    credentials: true,
    methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
  });

  app.setGlobalPrefix('api/v1');

  const swaggerConfig = new DocumentBuilder()
    .setTitle('LWflow Automation Platform API')
    .setDescription(
      'REST API for LWflow Android and Web clients: multi-tenant workspaces, RBAC, workflows, 40-category node registry, durable execution, Human/Auto/Conditional approvals, AI Gateway, encrypted Credential Vault, and social media integrations.',
    )
    .setVersion('1.0.0')
    .addBearerAuth()
    .build();
  const document = SwaggerModule.createDocument(app, swaggerConfig);
  SwaggerModule.setup('api/docs', app, document);
}

async function bootstrap() {
  const cfg = loadAppConfig();
  const app = await NestFactory.create(AppModule, { bodyParser: false });
  await configureLwflowApp(app);
  app.enableShutdownHooks();

  await app.listen(cfg.PORT);
  console.log(`LWflow API listening on port ${cfg.PORT} (/api/v1, Swagger at /api/docs)`);
}

if (require.main === module) {
  bootstrap().catch((err) => {
    console.error('Failed to start LWflow API', err);
    process.exit(1);
  });
}
