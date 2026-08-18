local stockKey = 'seckill:stock:' .. ARGV[1]
local orderKey = 'seckill:order:' .. ARGV[1]
local userId = ARGV[2]

if redis.call('srem', orderKey, userId) == 1 then
    redis.call('incrby', stockKey, 1)
    return 1
end

return 0
