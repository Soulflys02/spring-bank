import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './tests',
  use: {
    baseURL: 'http://localhost:4200',
  },
  webServer: [
    {
      command: './mvnw spring-boot:run',
      cwd: '../backend',
      url: 'http://localhost:8080',
      // The first start also downloads the Maven dependencies and the Docker images
      timeout: 180_000,
      env: {
        // Separate containers, removed with their data at the end
        SPRING_DOCKER_COMPOSE_ARGUMENTS: '--project-name=spring-bank-e2e',
        SPRING_DOCKER_COMPOSE_STOP_COMMAND: 'down',
        SPRING_DOCKER_COMPOSE_STOP_ARGUMENTS: '--volumes',
      },
      // Lets Spring remove the containers before it stops
      gracefulShutdown: { signal: 'SIGTERM', timeout: 30_000 },
    },
    {
      command: 'npm start',
      cwd: '../frontend',
      url: 'http://localhost:4200',
    },
  ],
});
