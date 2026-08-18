local stockKey = 'seckill:stock:' .. ARGV[1]
redis.call('incrby', stockKey, 1)
return 1
