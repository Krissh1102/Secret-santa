# Deployment

Prerequisites: AWS account and CLI configured (`aws configure` or SSO), SAM CLI, JDK 26 (or 25), Maven 3.9, Node 22, Docker for the Java 26 image option.
Nothing here has been run against a real AWS account by the author of this repo. Treat the first deploy as the verification step.

## 1. Test locally
```
cd backend && ./test-core.sh            # framework-free core tests, JDK 21+ and junit5
cd backend && mvn verify                # full build and DynamoDB Local integration test
cd frontend && npm ci && npm run build
```

## 2. Backend: Option A, managed java25 (simplest)
```
cd backend && mvn -Pjava25 -DskipTests package
cd ../infrastructure
sam deploy --guided --template-file template.yaml \
  --parameter-overrides DeployMode=zip-java25 \
    AdapterLayerArn=arn:aws:lambda:<REGION>:753240598075:layer:LambdaAdapterLayerX86:30 \
    FrontendOrigin=http://localhost:5173
```
## 2b. Backend: Option B, Java 26 container
```
cd backend && docker build -t secret-santa-api .
aws ecr create-repository --repository-name secret-santa-api
aws ecr get-login-password | docker login --username AWS --password-stdin <ACCOUNT>.dkr.ecr.<REGION>.amazonaws.com
docker tag secret-santa-api <ACCOUNT>.dkr.ecr.<REGION>.amazonaws.com/secret-santa-api:1 && docker push <same>
cd ../infrastructure && sam deploy --guided --parameter-overrides DeployMode=image-java26 ImageUri=<same>
```
Check the Web Adapter image tag and layer version against the project's releases before building.

## 3. Frontend on Amplify
1. Push the repo to GitHub. In Amplify choose Host web app, pick the repo, it will read `amplify.yml` (monorepo, `appRoot: frontend`).
2. Environment variables: `VITE_API_URL` (stack output ApiUrl), `VITE_COGNITO_USER_POOL_ID`, `VITE_COGNITO_CLIENT_ID`.
3. Rewrites and redirects: add `</^[^.]+$|\.(?!(css|gif|ico|jpg|js|png|txt|svg|woff|woff2|ttf|map|json)$)([^.]+$)/>` -> `/index.html` (200 rewrite) for client-side routes.
4. Re-deploy the stack with `FrontendOrigin=https://<branch>.<id>.amplifyapp.com` so CORS matches.

## 4. Smoke test (do this before claiming it works)
Sign up three accounts (verify the emails), create a group, join with the link, save wishlists, lock, draw, open each reveal, drop one person, confirm only affected users got a notification.
CloudWatch: log group `/aws/lambda/<stack>-api`, alarm `ErrorAlarm`.
