// The development realm is public on GitHub: this replaces what must not be used online
import { readFileSync, writeFileSync } from 'node:fs';

const { APP_URL, KEYCLOAK_BACK_CLIENT_SECRET } = process.env;
const realm = JSON.parse(readFileSync('/keycloak/spring-bank-realm.json', 'utf8'));
const client = (id) => realm.clients.find(({ clientId }) => clientId === id);

client('spring-bank-back').secret = KEYCLOAK_BACK_CLIENT_SECRET;
client('spring-bank-front').redirectUris = [`${APP_URL}/*`];
client('spring-bank-front').webOrigins = [APP_URL];

// Without its signing keys, Keycloak generates new ones
delete realm.components['org.keycloak.keys.KeyProvider'];

// Slows down password guessing
realm.bruteForceProtected = true;

writeFileSync('/import/spring-bank-realm.json', JSON.stringify(realm));
