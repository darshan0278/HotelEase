# Deploy HotelEase on free plans

The intended order is TiDB Cloud, Render, then Vercel. All three dashboards require access to your own accounts. Use a portfolio database with sample data.

## 1. Create the database

1. Sign in to TiDB Cloud and create a MySQL-compatible **Starter** cluster. Choose an available region near the backend.
2. In the cluster's Connect dialog, choose Java and copy the host, port, and username. Create a strong password there and save it in your password manager.
3. In a MySQL client using TLS, create the database with `CREATE DATABASE hotelease;`. Use a dedicated user for that database if your account allows it.
4. Use `jdbc:mysql://<host>:<port>/hotelease?sslMode=VERIFY_IDENTITY&serverTimezone=UTC` with the trust store or CA instructions supplied by TiDB. Keep the database URL, user, and password in Render.
5. Check the dashboard quota and backup options. The documented MySQL Starter allowance is 5 GiB of row storage and 50 million request units per month for each of the first five free instances. Quota exhaustion can prevent new connections. Export important sample data with a secure client and verify that it can be restored.

TiDB documents a fixed daily backup schedule and one day of retention on free Starter. [TiDB Starter quotas](https://docs.pingcap.com/tidbcloud/serverless-limitations/) · [TiDB backups](https://docs.pingcap.com/tidbcloud/backup-and-restore-serverless/)

## 2. Deploy the Spring API on Render

1. Sign in to Render and connect the GitHub account in **Account Settings**. Grant access to HotelEase.
2. Create a **Web Service** from the existing repository. Set the root directory to `backend`, runtime to **Docker**, and instance to **Free**. Set the health check path to `/actuator/health`.
3. Add `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, a randomly generated `JWT_SECRET` of at least 32 bytes, `COOKIE_SECURE=true`, and `COOKIE_SAME_SITE=Lax`. Use `ADMIN_EMAIL` and `ADMIN_PASSWORD` once to create your administrator, then remove the bootstrap password from the dashboard. The account persists in the database.
4. For sample inventory, add `SPRING_PROFILES_ACTIVE=demo`. Flyway still runs on MySQL in this profile. Review migration output before continuing.
5. Open the Render URL with `/actuator/health` appended and confirm it returns `UP`. Also open `/api/hotels` and confirm the expected inventory.

Render documents a 15-minute idle timeout, roughly one minute to wake, and 750 free instance hours per workspace per month. The web service filesystem is ephemeral. [Render free service limits](https://render.com/docs/free)

## 3. Deploy the React frontend on Vercel

1. Sign in to Vercel with GitHub, choose **Add New → Project**, and import HotelEase under **Hobby** for personal portfolio use.
2. Set the root directory to `frontend` and select the Vite preset. Use `npm ci`, `npm run build`, and the `dist` output directory.
3. Add `frontend/vercel.json`, replace the example Render origin with your actual HTTPS Render URL, and commit the file for the deployment. Keep `VITE_API_BASE_URL=/api` so the browser uses the frontend origin for cookies.

```json
{
  "rewrites": [
    { "source": "/api/:path*", "destination": "https://YOUR-RENDER-SERVICE.onrender.com/api/:path*" },
    { "source": "/:path*", "destination": "/index.html" }
  ]
}
```

4. Set `APP_CORS_ALLOWED_ORIGINS` on Render to the exact final frontend origin, such as `https://your-hotelease.vercel.app`. Redeploy the backend after updating the setting.
5. Verify that a direct link to a hotel route loads, then use the frontend to register, log in, reserve, simulate payment, cancel, and sign out. Use an admin session to verify access and review moderation. Check cookie flags, backend logs, and booking persistence after a restart.

[Vercel Hobby terms](https://vercel.com/docs/plans/hobby) · [Vercel external rewrites](https://vercel.com/docs/routing/rewrites)