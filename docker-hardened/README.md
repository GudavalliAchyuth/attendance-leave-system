# Isolated Docker builds

Run `node docker-hardened/verify.mjs` in the repository root with Docker Desktop
using Linux containers, Node 22, Git, tar and a local aquasec/trivy:0.77.0 image.
Use `node --test docker-hardened/policy.test.mjs` for the policy tests alone.
The harness selects desktop-linux. Adjust the context explicitly for future CI.

The verifier takes backend, frontend and the test initializer from Git HEAD.
It reads Dockerfiles and Nginx configuration from the current docker-hardened
directory. This allows a local review before committing. It checks for pending
application edits and builds in a temporary directory. Each Dockerfile has a
matching allowlist. Keep those files together. No application ports are
published. Temporary credentials are passed to the disposable services.

## Build and review

The build pins the six base references by digest. OS package updates and Maven
resolution still require repositories and may change results over time. The
database uses a custom gosu build pinned to upstream 1.20 source, with Go 1.27
and x/sys v0.44.0. Review upstream releases, licenses, build provenance and
checksums before publishing images. Refresh the pinned digests periodically.
Use the project root as build context, for example
`docker build -f docker-hardened/web.Dockerfile -t calibo-web:review .`.

Reports are under CaliboSecurityReports/hardened-* in the home directory.
The application revision label covers Git application inputs only.
A missing inventory, an unreviewed nginx version, a priority finding, or a
failed smoke check blocks success. Exit 2 requires review. Review medium and
low findings separately. The Java entry count is a baseline, not proof of
complete coverage. Review it on dependency changes. Recheck Nginx advisories
when updating the December 2026 review floor. Re-run the separate regression
suite because Maven packaging skips tests. Generated image tags, build cache,
Trivy cache and reports remain. Check Docker cleanup after interruptions.

## Boundaries

The trial uses an internal network, a fresh tmpfs database, the local test
initializer mounted only during verification and the prod Spring profile.
The DB image has no built-in application account. Real deployments need
dedicated role provisioning, persistence, protected secrets and backup plans.
The smoke test checks fresh startup, migrations, static routing and a proxied
CSRF response over HTTP. It does not verify TLS, authenticated sessions or
production permissions. Configure trusted ingress, privacy-aware logging
and monitoring before rollout. This package does not change the local
Compose stack or deploy anything.
