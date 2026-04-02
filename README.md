# Redis Clone

A lightweight Redis-compatible server implementation in Java with support for core Redis commands and RESP protocol.

## Features

- **RESP Protocol**: Full Redis Serialization Protocol support
- **Core Commands**: PING, SET, GET, INCR, EXISTS, DEL, QUIT
- **TTL Support**: Key expiration with EX parameter
- **Concurrent Clients**: Thread-safe multi-client handling
- **AOF Persistence**: Append-only file logging for data durability
- **LRU Eviction**: Automatic memory management with configurable limits

## Architecture

### Data Storage
- **ConcurrentHashMap**: Thread-safe key-value storage for high concurrency
- **LRU Eviction**: Access-based eviction when memory limit (100 keys) is reached
- **TTL Management**: Background thread for expired key cleanup

### Threading Model
- **ThreadPoolExecutor**: Configurable connection pool (5-10 threads)
- **Async AOF Logging**: Non-blocking persistence with dedicated writer thread
- **Lock-free Operations**: ConcurrentHashMap eliminates synchronization bottlenecks

### Network Layer
- **ServerSocket**: TCP server on port 6379 (Redis default)
- **RESP Parser**: Handles Redis protocol parsing and response formatting
- **Client Handlers**: Individual thread per client connection

## Supported Commands

| Command | Description | Example |
|---------|-------------|---------|
| PING | Test connectivity | `PING` → `+PONG` |
| SET | Store key-value pair | `SET key value` → `+OK` |
| SET EX | Store with TTL | `SET key value EX 60` → `+OK` |
| GET | Retrieve value | `GET key` → `$5\r\nvalue` |
| INCR | Increment numeric value | `INCR counter` → `:1` |
| EXISTS | Check key existence | `EXISTS key` → `:1` |
| DEL | Delete key | `DEL key` → `:1` |
| QUIT | Close connection | `QUIT` → `+OK` |

## Quick Start

### Compile and Run
```bash
mvn compile
java -cp target/classes com.ash.Server
```

### Connect with Redis CLI
```bash
redis-cli -p 6379
127.0.0.1:6379> PING
PONG
127.0.0.1:6379> SET hello world
OK
127.0.0.1:6379> GET hello
"world"
```

### Connect with Telnet
```bash
telnet localhost 6379
*1
$4
PING
```

## Design Decisions

### Why ConcurrentHashMap?
- **Performance**: Lock-free reads, segmented writes
- **Scalability**: Better than synchronized HashMap under load
- **Thread Safety**: Built-in concurrent access without external locking

### Why ThreadPoolExecutor?
- **Resource Control**: Bounded thread creation prevents resource exhaustion
- **Backpressure**: CallerRunsPolicy handles overload gracefully
- **Configurability**: Adjustable core/max threads based on load

### Why Async AOF?
- **Non-blocking**: I/O operations don't block command processing
- **Batching**: Multiple commands can be batched for efficiency
- **Reliability**: Dedicated thread ensures persistence consistency

### LRU Implementation
- **Access Tracking**: Atomic counters track key access patterns
- **Lazy Eviction**: Eviction triggered only when limit exceeded
- **O(n) Complexity**: Simple linear scan for LRU candidate

## Performance

- **Throughput**: ~1,400 operations/second (5 concurrent clients)
- **Memory**: Fixed 100-key limit with LRU eviction
- **Latency**: Sub-millisecond response times for cached operations
- **Concurrency**: Handles multiple simultaneous client connections

## Persistence

- **AOF Format**: Human-readable append-only log
- **Recovery**: Automatic replay on server restart
- **Durability**: Configurable fsync policies (currently immediate)

## Testing

Includes comprehensive test suite covering:
- Basic command functionality
- Concurrent client operations
- Error handling and edge cases
- Performance benchmarking

## Limitations

- **Memory Only**: No disk-based storage beyond AOF
- **Single Instance**: No clustering or replication
- **Limited Commands**: Subset of Redis command set
- **No Pub/Sub**: Message queuing not implemented
- **Fixed Limits**: Hardcoded memory and connection limits

## Future Enhancements

- Additional Redis commands (LPUSH, RPOP, HSET, etc.)
- Configurable memory limits and eviction policies
- Master-slave replication
- Pub/Sub messaging
- Lua scripting support
- Cluster mode