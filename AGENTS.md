# Local work and deployment

- Perform all agent work on the local Windows machine, then commit and push to Git.
- Never access or operate the VPS directly, including read-only SSH, SCP, SFTP, remote commands, or manual file uploads. Do not make exceptions for verification or urgent fixes.
- Deployment belongs to the existing GitHub Actions workflow in `.github/workflows/deploy.yml`, which runs `deploy.sh`. Do not deploy from the agent session.
- Project Git operations, builds, and file creation in the deployment pipeline must run as `deploy`, never `root`. Keep privileged service operations within the existing deployment script.
- Validate deployment changes locally with `tools/item-id-sync/test_deploy.py`. After pushing, distinguish local checks from the pipeline's deployment result; do not claim VPS verification without pipeline evidence.
- Keep review reports and backups out of Maven build output directories when they need to survive `mvn clean`.

# Minimal changes

- Inspect and reuse existing implementations and tests. Prefer the smallest complete fix.
- Preserve existing data and backups. Never solve deployment permission failures with broad deletion, recursive permission changes, or `chmod 777`.
