package io.kayzen.util;

import io.netty.util.Recycler;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

public final class PooledByteBuffer {

  // Allocating a ByteBuffer of 1024 bytes even if we use only a small portion of it
  // this is to support bigger payload in future without changing the allocation size
  private static final int BYTES = 1024;
  private static final Recycler<PooledByteBuffer> RECYCLER = new Recycler<>() {
    @Override
    protected PooledByteBuffer newObject(Handle<PooledByteBuffer> handle) {
      return new PooledByteBuffer(handle);
    }
  };

  private final ByteBuffer buffer;
  private final Recycler.Handle<PooledByteBuffer> handle;

  private PooledByteBuffer(Recycler.Handle<PooledByteBuffer> handle) {
    this.buffer = ByteBuffer.allocateDirect(BYTES).order(ByteOrder.nativeOrder());
    this.handle = handle;
  }

  public static PooledByteBuffer getPooledBuffer(List<PooledByteBuffer> recyclablePooledBuffers) {
    PooledByteBuffer pb = RECYCLER.get();
    pb.buffer.clear();
    recyclablePooledBuffers.add(pb);
    return pb;
  }

  public void recycle() {
    buffer.clear();
    handle.recycle(this);
  }

  public ByteBuffer getBuffer() {
    return buffer;
  }
}
