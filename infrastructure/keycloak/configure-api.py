#!/usr/bin/env python3
"""Configure the local Atlas API client, permissions and audience mapper.

Credentials come from environment variables or infrastructure/.env; never printed.
Existing user memberships and unrelated roles are preserved.
"""
import json
import os
import re
import sys
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import Request, urlopen


def main():
    config = {}
    env_file = Path(__file__).resolve().parents[1] / '.env'
    if env_file.exists():
        for line in env_file.read_text().splitlines():
            if line.strip() and not line.lstrip().startswith('#') and '=' in line:
                key, value = line.split('=', 1)
                config[key.strip()] = value.strip().strip('\"\'')
    config.update(os.environ)
    base = config.get('KEYCLOAK_URL', 'http://localhost:' + config.get('KEYCLOAK_PORT', '8280')).rstrip('/')
    if not base.startswith(('http://localhost:', 'http://127.0.0.1:')):
        raise RuntimeError('This learning setup script only targets local Keycloak')
    password = config.get('KEYCLOAK_ADMIN_PASSWORD')
    if not password:
        raise RuntimeError('Set KEYCLOAK_ADMIN_PASSWORD in infrastructure/.env or the environment')
    login = urlencode({'client_id': 'admin-cli', 'grant_type': 'password',
                       'username': config.get('KEYCLOAK_ADMIN', 'admin'), 'password': password}).encode()
    with urlopen(Request(base + '/realms/master/protocol/openid-connect/token', data=login), timeout=10) as response:
        token = json.load(response)['access_token']

    def api(method, path, payload=None):
        data = json.dumps(payload).encode() if payload is not None else None
        request = Request(base + '/admin/realms/atlas' + path, data=data, method=method,
                          headers={'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json'})
        with urlopen(request, timeout=10) as response:
            body = response.read()
            return json.loads(body) if body else None

    clients = api('GET', '/clients')
    web = next((c for c in clients if c['clientId'] == 'atlas-web'), None)
    if web is None:
        raise RuntimeError('Missing atlas-web client: finish the Phase 2 PKCE setup first')
    # Preflight groups before changing any configuration.
    def flatten(groups):
        for group in groups:
            yield group
            yield from flatten(group.get('subGroups', []))
    groups = list(flatten(api('GET', '/groups?briefRepresentation=false')))
    normalize = lambda name: re.sub('[^a-z]', '', name.lower())
    matrix = [({'propertyoperations'}, ['identity-read', 'identity-write']),
              ({'engineering'}, ['identity-read']),
              ({'platformadministration', 'platformadmins', 'platformadmin'},
               ['identity-read', 'identity-write', 'identity-delete'])]
    mappings = []
    for names, permissions in matrix:
        matches = [g for g in groups if normalize(g['name']) in names]
        if len(matches) != 1:
            raise RuntimeError('Expected one group matching ' + '/'.join(sorted(names))
                               + '; found groups: ' + ', '.join(g['name'] for g in groups))
        mappings.append((matches[0], permissions))

    resource = next((c for c in clients if c['clientId'] == 'atlas-api'), None)
    representation = dict(resource or {})
    representation.update(clientId='atlas-api', name='Atlas Backend API',
                          description='Resource server for Atlas backend APIs', protocol='openid-connect',
                          enabled=True, publicClient=True, bearerOnly=False,
                          standardFlowEnabled=False, directAccessGrantsEnabled=False,
                          implicitFlowEnabled=False, serviceAccountsEnabled=False,
                          authorizationServicesEnabled=False, redirectUris=[], webOrigins=[], rootUrl='')
    representation.setdefault('attributes', {}).update({
        'oauth2.device.authorization.grant.enabled': 'false',
        'oidc.ciba.grant.enabled': 'false'})
    api('PUT' if resource else 'POST', '/clients/' + resource['id'] if resource else '/clients', representation)
    resource = next(c for c in api('GET', '/clients') if c['clientId'] == 'atlas-api')
    client_path = '/clients/' + resource['id']
    roles = {r['name']: r for r in api('GET', client_path + '/roles')}
    for name, description in [('identity-read', 'Retrieve and search identities'),
                              ('identity-write', 'Create and update identities'),
                              ('identity-delete', 'Delete identities')]:
        if name not in roles:
            api('POST', client_path + '/roles', {'name': name, 'description': description})
    roles = {r['name']: r for r in api('GET', client_path + '/roles')}
    for group, permissions in mappings:
        api('POST', '/groups/' + group['id'] + '/role-mappings/clients/' + resource['id'],
            [roles[name] for name in permissions])
        print(group['name'] + ': assigned ' + ', '.join(permissions))

    scopes = api('GET', '/client-scopes')
    scope = next((s for s in scopes if s['name'] == 'atlas-api-access'), None)
    if scope is None:
        api('POST', '/client-scopes', {'name': 'atlas-api-access', 'protocol': 'openid-connect',
            'attributes': {'display.on.consent.screen': 'false', 'include.in.token.scope': 'true'}})
        scope = next(s for s in api('GET', '/client-scopes') if s['name'] == 'atlas-api-access')
    mapper_path = '/client-scopes/' + scope['id'] + '/protocol-mappers/models'
    mapper = next((m for m in api('GET', mapper_path) if m['name'] == 'atlas-api-audience'), None)
    representation = {'name': 'atlas-api-audience', 'protocol': 'openid-connect',
        'protocolMapper': 'oidc-audience-mapper', 'consentRequired': False,
        'config': {'included.client.audience': 'atlas-api', 'access.token.claim': 'true', 'id.token.claim': 'false'}}
    if mapper:
        representation['id'] = mapper['id']
    api('PUT' if mapper else 'POST', mapper_path + '/' + mapper['id'] if mapper else mapper_path, representation)
    api('POST', '/client-scopes/' + scope['id'] + '/scope-mappings/clients/' + resource['id'],
        [roles[name] for name in ['identity-read', 'identity-write', 'identity-delete']])
    api('PUT', '/clients/' + web['id'] + '/default-client-scopes/' + scope['id'])
    print('atlas-api-access attached to atlas-web as a default scope')
    print('Log in again using Authorization Code + PKCE; old tokens do not gain the new claims.')
    print('Create admin-test and set its password interactively, then join Platform Administration.')


if __name__ == '__main__':
    try:
        main()
    except HTTPError as error:
        sys.exit('Keycloak HTTP ' + str(error.code) + '; check credentials and realm configuration')
    except Exception as error:
        sys.exit(str(error))
