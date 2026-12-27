SET LOCAL lock_timeout = '5s';

UPDATE ward_device_tokens
SET token = encode(sha256(convert_to(token, 'UTF8')), 'hex')
WHERE length(token) <> 64;
