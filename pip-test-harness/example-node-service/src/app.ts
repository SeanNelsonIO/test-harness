import express, { Request, Response, NextFunction } from 'express';
import axios from 'axios';
import { Pool } from 'pg';
import { randomUUID } from 'crypto';

export function createApp(downstreamBaseUrl: string, pool: Pool): express.Express {
  const app = express();
  app.use(express.json());

  // GET /claim/:claimantId — proxy to downstream, return claim data or 404
  app.get('/claim/:claimantId', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const { claimantId } = req.params;
      const downstream = await axios.get<unknown>(
        `${downstreamBaseUrl}/claim/${claimantId}`,
        { headers: { 'Accept': 'application/json' } },
      );
      res.status(200).json(downstream.data);
    } catch (err: unknown) {
      if (axios.isAxiosError(err) && err.response?.status === 404) {
        res.status(404).json({ error: 'NOT_FOUND', message: 'Claim not found' });
      } else if (axios.isAxiosError(err)) {
        res.status(502).json({ error: 'BAD_GATEWAY', message: 'Downstream error' });
      } else {
        next(err);
      }
    }
  });

  // POST /claim — persist to DB and return 201 with the claim ID
  app.post('/claim', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const testId = req.headers['x-test-id'] as string | undefined;
      const { claimantId, nino } = req.body as { claimantId: string; nino: string };

      const id = randomUUID();
      const submittedAt = new Date().toISOString();

      await pool.query(
        `INSERT INTO claims (id, claimant_id, status, submitted_at, test_id)
         VALUES ($1, $2, $3, $4, $5)`,
        [id, claimantId, 'SUBMITTED', submittedAt, testId ?? null],
      );

      res.status(201).json({ id, claimantId, status: 'SUBMITTED', submittedAt, nino });
    } catch (err) {
      next(err);
    }
  });

  // Simple HTML page for Playwright UI tests
  app.get('/ui/claim/:claimantId', async (req: Request, res: Response, next: NextFunction) => {
    try {
      const { claimantId } = req.params;
      const downstream = await axios.get<{ claimantId?: string; status?: string }>(
        `${downstreamBaseUrl}/claim/${claimantId}`,
      );
      const { status } = downstream.data;
      res.status(200).send(`
        <!DOCTYPE html>
        <html>
          <head><title>Claim</title></head>
          <body>
            <h1>Claim for ${claimantId}</h1>
            <p id="claimant-id">${claimantId}</p>
            <p id="status">${status ?? 'Unknown'}</p>
          </body>
        </html>
      `);
    } catch (err: unknown) {
      if (axios.isAxiosError(err) && err.response?.status === 404) {
        res.status(404).send('<html><body><p id="error">Claim not found</p></body></html>');
      } else {
        next(err);
      }
    }
  });

  return app;
}
