import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateEloDelta,
  hashPassword,
  signJwt,
  verifyJwt,
  verifyPassword,
} from '../src/auth/jwt.js';

test('JWT sign and verify roundtrip', () => {
  const token = signJwt({
    sub: 'user-123',
    username: 'efsane_oyuncu',
    displayName: 'Efsane Oyuncu',
  });
  const decoded = verifyJwt(token);
  assert.ok(decoded);
  assert.equal(decoded.sub, 'user-123');
  assert.equal(decoded.username, 'efsane_oyuncu');
});

test('JWT verification rejects tampered token', () => {
  const token = signJwt({
    sub: 'user-123',
    username: 'test',
    displayName: 'Test',
  });
  const tampered = `${token.slice(0, -2)}xx`;
  assert.equal(verifyJwt(tampered), null);
});

test('scrypt password hash and verification', () => {
  const hash = hashPassword('GucluSifre123!');
  assert.equal(verifyPassword('GucluSifre123!', hash), true);
  assert.equal(verifyPassword('YanlisSifre', hash), false);
});

test('ELO delta calculation awards positive delta on win', () => {
  const winDelta = calculateEloDelta(1000, 1000, 1);
  const lossDelta = calculateEloDelta(1000, 1000, 0);
  assert.equal(winDelta, 16);
  assert.equal(lossDelta, -16);
});
