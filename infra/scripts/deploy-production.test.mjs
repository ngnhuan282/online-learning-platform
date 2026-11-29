import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';

const workflow = readFileSync(new URL('../../.github/workflows/deploy-production.yml', import.meta.url), 'utf8');
const remote = workflow.replace(/\r\n/g, '\n').match(/<< 'EOF'\n([\s\S]*?)^ {10}EOF$/m);
assert.ok(remote, 'The production deploy workflow must contain the remote Bash script');
const script = remote[1].replace(/^ {10}/gm, '').replace(/^APP_DIR=.*$/m, 'APP_DIR="$DEPLOY_TEST_DIR"');

// Exercise the deployed Bash control flow while keeping every external command inside the fixture.
const stubs = String.raw`
record() { printf '%s\n' "$1" >> "$DEPLOY_TEST_DIR/calls"; }
git() { if [ "$1" = 'rev-parse' ]; then printf '%s\n' 'abc123abc123'; fi; }
node() {
  record "node:$2"
  if [ "$2" = 'up' ] && [ "$DEPLOY_TEST_FAIL_STARTUP" = 'true' ]; then return 1; fi
  if [ "$2" = 'backup' ]; then
    if [ "$BACKUP_TEST_MODE" = 'failed' ]; then return 1; fi
    while [ "$#" -gt 1 ]; do shift; done
    printf '%s\n' 'test archive' > "$1"
    if [ "$BACKUP_TEST_MODE" != 'missing-manifest' ]; then printf '%s\n' '{}' > "$1.json"; fi
  fi
}
docker() {
  case "$*" in
    *' up -d '* ) record 'mysql:ready' ;;
    *' exec -T mysql '* )
      case "$(cat)" in
        'SET @dictation_seed_only = 1;'* ) record 'mysql:dictation-only' ;;
        * ) printf '%s\n' 'Unexpected MySQL command' >&2; return 1 ;;
      esac ;;
    'image prune '* | 'builder prune '* ) ;;
    * ) printf '%s\n' 'Unexpected Docker command' >&2; return 1 ;;
  esac
}
`;

function runDeploy(t, { backup = 'success', failStartup = false } = {}) {
  const directory = mkdtempSync(join(tmpdir(), 'production-deploy-test-'));
  t.after(() => rmSync(directory, { recursive: true, force: true }));
  mkdirSync(join(directory, 'infra', 'mysql'), { recursive: true });
  writeFileSync(join(directory, '.env.production'), 'RELEASE_TAG=previous-release\n');
  writeFileSync(join(directory, 'infra', 'mysql', 'seed-data.sql'), '-- disposable fixture\n');
  const result = spawnSync('bash', ['-se'], {
    cwd: directory,
    encoding: 'utf8',
    env: {
      ...process.env,
      DEPLOY_TEST_DIR: directory,
      BACKUP_TEST_MODE: backup,
      DEPLOY_TEST_FAIL_STARTUP: String(failStartup),
    },
    input: stubs + script,
  });
  if (result.error) throw result.error;
  const calls = readFileSync(join(directory, 'calls'), 'utf8').trim().split('\n');
  return { ...result, calls };
}

test('production workflow permits manual deploy without a database reset option', () => {
  assert.match(workflow, /^  workflow_dispatch:/m);
  assert.doesNotMatch(workflow, /reset_seed|force_reset_seed|drop\s+database/i);
});

test('deploy backs up and starts Flyway before refreshing only Dictation fixtures', t => {
  const result = runDeploy(t);
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(result.calls, ['node:check', 'mysql:ready', 'node:backup', 'node:up', 'mysql:dictation-only', 'node:status']);
});

for (const backup of ['failed', 'missing-manifest']) {
  test(`deploy leaves the running application in place when the backup is ${backup}`, t => {
    const result = runDeploy(t, { backup });
    assert.notEqual(result.status, 0);
    assert.deepEqual(result.calls, ['node:check', 'mysql:ready', 'node:backup']);
  });
}

test('deploy stops on startup errors without refreshing Dictation fixtures', t => {
  const result = runDeploy(t, { failStartup: true });
  assert.notEqual(result.status, 0);
  assert.deepEqual(result.calls, ['node:check', 'mysql:ready', 'node:backup', 'node:up']);
});
