-- V6: Demo 本地用户。第一版不做注册登录，学习单元接口默认使用这个用户。
INSERT INTO app_user (id, username, status, created_at)
VALUES (
    '11111111-1111-4111-8111-111111111111',
    'local',
    'ACTIVE',
    UTC_TIMESTAMP(3)
);
