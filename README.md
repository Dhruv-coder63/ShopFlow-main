# ShopFlow

ShopFlow is a Spring Boot storefront. Product detail dialogs show in-stock related picks: Gemini selects catalog items when available, and catalog matching provides up to four fallback picks.

## Google Search Console

1. Deploy ShopFlow to its public HTTPS domain and set `SHOPFLOW_PUBLIC_URL` to the canonical site origin, for example `https://shop.example.com` (no trailing slash).
2. In Google Search Console, add the matching **URL-prefix** property. Choose HTML tag verification and copy only the token from the `content` value Google provides.
3. Set `GOOGLE_SITE_VERIFICATION` to that token in the deployment environment, then restart/redeploy ShopFlow. The home page will emit the verification meta tag; when the token is unset, it omits the tag.
4. Use Search Console's verification flow. Once verified, submit `https://shop.example.com/sitemap.xml` as the sitemap.

ShopFlow exposes `/robots.txt` with the sitemap location and `/sitemap.xml` with the home page. Product details currently open in a client-side modal and do not have individual crawlable URLs.

## Configuration

The application also requires `MONGODB_URI`, `GEMINI_API_KEY`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, and `JWT_SECRET`. `SHOPFLOW_PUBLIC_URL` and `GOOGLE_SITE_VERIFICATION` are optional; the former defaults to `http://localhost:8080` and should be set to the public domain in production.
