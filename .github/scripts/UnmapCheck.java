import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/**
 * Checks that InputManager.unmap() releases a mapped buffer on the running Java.
 * The Gradle tests run only on Java 8, so CI runs this on newer Java, with the
 * compiled core classes on the class path:
 *
 *   java -cp <core classes> .github/scripts/UnmapCheck.java
 *
 * It exits with status 1 if the mapping is not released.
 */
public class UnmapCheck {
  public static void main(String[] args) throws Exception {
    BufferPoolMXBean mappedPool = null;
    for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
      if ("mapped".equals(pool.getName())) {
        mappedPool = pool;
      }
    }
    if (mappedPool == null) {
      throw new IllegalStateException("no mapped buffer pool on this JVM");
    }

    Method unmap = Class.forName("net.sf.cotta.io.InputManager")
        .getDeclaredMethod("unmap", ByteBuffer.class);
    unmap.setAccessible(true);

    File file = File.createTempFile("cotta-unmap", ".txt");
    try {
      try (FileOutputStream out = new FileOutputStream(file)) {
        out.write("1234567890".getBytes("US-ASCII"));
      }
      long countBefore = mappedPool.getCount();
      MappedByteBuffer buffer;
      try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
        buffer = raf.getChannel().map(FileChannel.MapMode.READ_ONLY, 0, 10);
      }
      long countMapped = mappedPool.getCount();
      unmap.invoke(null, buffer);
      long countAfter = mappedPool.getCount();
      System.out.println("Java " + System.getProperty("java.version")
          + ": mapped buffers before=" + countBefore + " mapped=" + countMapped
          + " after unmap=" + countAfter);
      if (countMapped != countBefore + 1 || countAfter != countBefore) {
        System.out.println("FAIL: unmap() did not release the mapped buffer");
        System.exit(1);
      }
    } finally {
      file.delete();
    }
  }
}
