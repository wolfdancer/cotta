package net.sf.cotta.ftp;

import net.sf.cotta.test.TestCase;
import net.sf.cotta.test.TestFixture;
import org.apache.commons.net.ftp.FTPClient;
import org.mockftpserver.fake.FakeFtpServer;
import org.mockftpserver.fake.UserAccount;
import org.mockftpserver.fake.filesystem.DirectoryEntry;
import org.mockftpserver.fake.filesystem.UnixFakeFileSystem;

import java.io.IOException;

public class FtpFixture implements TestFixture {
  private FakeFtpServer ftpServer;

  public void setUp() throws InterruptedException {
    ftpServer = new FakeFtpServer();
    // Port 0 lets the server take a free port. A fixed port can be taken by
    // another service: on macOS, launchd listens on localhost:8021.
    ftpServer.setServerControlPort(0);
    ftpServer.addUserAccount(new UserAccount("anonymous", "test@test.com", "/"));
    ftpServer.start();
    // start() returns before the server listens, and the port is known only then.
    long deadline = System.currentTimeMillis() + 10000;
    while (!ftpServer.isStarted()) {
      if (System.currentTimeMillis() > deadline) {
        throw new IllegalStateException("the test FTP server did not start in 10 seconds");
      }
      Thread.sleep(10);
    }
  }

  public void tearDown() {
    ftpServer.stop();
  }

  public void beforeMethod(TestCase testCase) throws IOException {
    UnixFakeFileSystem fileSystem = new UnixFakeFileSystem();
    fileSystem.setCreateParentDirectoriesAutomatically(true);
    ftpServer.setFileSystem(fileSystem);
    fileSystem.add(new DirectoryEntry("/"));
    testCase.inject(fileSystem);
    FTPClient ftpClient = new FTPClient();
    ftpClient.connect("localhost", ftpServer.getServerControlPort());
    ftpClient.login("anonymous", "test@test.com");
    testCase.inject(ftpClient);
  }

  public void afterMethod(TestCase testCase) {
  }
}
