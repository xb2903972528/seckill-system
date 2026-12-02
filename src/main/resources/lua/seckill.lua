-- 秒杀库存原子扣减脚本
-- KEYS[1] = 库存 key        seckill:stock:{seckillId}
-- KEYS[2] = 已购用户 set     seckill:users:{seckillId}
-- ARGV[1] = userId
--
-- 返回值：
--   1  → 抢购成功（库存已扣减，用户已记录）
--   0  → 库存不足
--  -1  → 库存未初始化（没预热）
--  -2  → 重复下单（该用户已抢过）
--
-- 为什么用 Lua：
--   Redis 执行脚本是单线程、原子的，中间不会插入其他命令。
--   如果分成 GET / 判断 / DECR 三次网络往返，并发下必然超卖。

local stock = redis.call('GET', KEYS[1])
if not stock then
    return -1
end

if tonumber(stock) <= 0 then
    return 0
end

if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then
    return -2
end

redis.call('DECR', KEYS[1])
redis.call('SADD', KEYS[2], ARGV[1])
return 1
