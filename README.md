# ShopFlow

ShopFlow is a Spring Boot storefront. Product detail dialogs show in-stock related picks: Gemini selects catalog items when available, and catalog matching provides up to four fallback picks.

The home page includes live product suggestions and multi-word search across names, brands, categories and descriptions. It shows up to eight featured products from the catalog and includes a sign-in protected AI combo builder. Shoppers provide an occasion, budget and optional style; Gemini selects only in-stock catalog products and the server validates the total against the budget before returning the combo. The AI shopping assistant is grounded at runtime in the live catalog, saved shopping preferences and supplied storefront information; this is prompt/context configuration, not model fine-tuning. It understands English, Hindi and Hinglish shopping requests. It can look up only the signed-in customer's recent orders directly from the order service, without sending order details to Gemini.

Admins can search Google Images for the product name, brand and category from the product form, then paste a direct image URL into the form. Use image sources you have permission to use; Google Images search links are not themselves product image URLs.

## Google Search Console

1. Deploy ShopFlow to its public HTTPS domain and set `SHOPFLOW_PUBLIC_URL` to the canonical site origin, for example `https://shop.example.com` (no trailing slash).
2. In Google Search Console, add the matching **URL-prefix** property. Choose HTML tag verification and copy only the token from the `content` value Google provides.
3. Set `GOOGLE_SITE_VERIFICATION` to that token in the deployment environment, then restart/redeploy ShopFlow. The home page will emit the verification meta tag; when the token is unset, it omits the tag.
4. Use Search Console's verification flow. Once verified, submit `https://shop.example.com/sitemap.xml` as the sitemap.

ShopFlow exposes `/robots.txt` with the sitemap location and `/sitemap.xml` with the home page. Product details currently open in a client-side modal and do not have individual crawlable URLs.

## Configuration

The application also requires `MONGODB_URI`, `GEMINI_API_KEY`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, and `JWT_SECRET`. `SHOPFLOW_PUBLIC_URL` and `GOOGLE_SITE_VERIFICATION` are optional; the former defaults to `http://localhost:8080` and should be set to the public domain in production.

## Run locally

Do not open `index.html` directly from the file system; the browser needs the Spring Boot server to provide `/api` endpoints. In PowerShell, set the required variables for the current terminal session, then start the app from the project directory:

```powershell
$env:MONGODB_URI = "mongodb://localhost:27017/shopflow"
$env:GEMINI_API_KEY = "<your Gemini API key>"
$env:RAZORPAY_KEY_ID = "<your Razorpay key ID>"
$env:RAZORPAY_KEY_SECRET = "<your Razorpay secret>"
$env:RAZORPAY_WEBHOOK_SECRET = "<your Razorpay webhook secret>"
$env:JWT_SECRET = "<a secret with at least 32 characters>"
.\mvnw.cmd spring-boot:run
```

Use your actual MongoDB connection string and ensure MongoDB is reachable. Keep real secrets in your local environment; do not commit them. Once Spring Boot starts, open `http://localhost:8080`.

## Brands, caching and Docker

Products support an optional brand field. Public clients can filter with `GET /api/products/brand/{brand}`, and storefront search already includes brand names. Product list reads use a local in-memory cache; create, update, and delete operations clear that cache. Redis is not required.

To run the full local stack, set the required API secrets above in PowerShell and run:

```powershell
docker compose up --build
```

Compose starts ShopFlow and MongoDB.
