package net.sf.cotta.io;

import net.sf.cotta.TestCase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

public class InputManagerTest extends TestCase {

  public void testUnmapReleasesMappedBufferOnRunningJava() throws Exception {
    BufferPoolMXBean mappedPool = mappedBufferPool();
    File file = File.createTempFile("cotta-unmap", ".txt");
    try {
      FileOutputStream out = new FileOutputStream(file);
      out.write("1234567890".getBytes("US-ASCII"));
      out.close();

      long countBefore = mappedPool.getCount();
      RandomAccessFile raf = new RandomAccessFile(file, "r");
      FileChannel channel = raf.getChannel();
      MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_ONLY, 0, 10);
      channel.close();
      raf.close();
      ensure.that(mappedPool.getCount()).eq(countBefore + 1);

      // Deleting a mapped file succeeds on Linux and macOS, so the JVM's own
      // count of mapped buffers is what shows that the mapping was released.
      InputManager.unmap(buffer);
      ensure.that(mappedPool.getCount()).eq(countBefore);
    } finally {
      file.delete();
    }
  }

  private BufferPoolMXBean mappedBufferPool() {
    for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
      if ("mapped".equals(pool.getName())) {
        return pool;
      }
    }
    throw new IllegalStateException("no mapped buffer pool on this JVM");
  }
}
