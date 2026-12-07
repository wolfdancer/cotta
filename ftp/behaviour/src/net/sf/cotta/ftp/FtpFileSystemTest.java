package net.sf.cotta.ftp;

import net.sf.cotta.PathContent;
import net.sf.cotta.TIoException;
import net.sf.cotta.system.FileSystem;
import net.sf.cotta.TPath;
import net.sf.cotta.ftp.client.commonsNet.CommonsNetFtpClient;
import net.sf.cotta.io.OutputMode;
import net.sf.cotta.test.assertion.CodeBlock;
import org.apache.commons.io.IOUtils;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.mockftpserver.fake.filesystem.DirectoryEntry;
import org.mockftpserver.fake.filesystem.FileEntry;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;

public class FtpFileSystemTest extends FtpTestCase {

  private FileSystem fileSystem;

  public void beforeMethod() throws Exception {
    super.beforeMethod();
    fileSystem = new FtpFileSystem(new CommonsNetFtpClient(ftpClient));
  }

  public void testTellFileExistsOrNot() {
    ensure.that(fileSystem.fileExists(path("/testFile"))).isFalse();
    ftpServerFileSystem.add(new FileEntry("/testFile"));
    ensure.that(fileSystem.fileExists(path("/testFile"))).isTrue();
  }

  public void testTellDirExistsOrNot() throws IOException {
    ensure.that(fileSystem.dirExists(path("/"))).isTrue();
    ensure.that(fileSystem.dirExists(path("/abc"))).isFalse();
    ftpClient.makeDirectory("abc");
    ensure.that(fileSystem.dirExists(path("/abc"))).isTrue();
    ftpClient.changeWorkingDirectory("abc");
    ftpClient.makeDirectory("def");
    ensure.that(fileSystem.dirExists(path("/abc/def"))).isTrue();
  }

  public void testLeaveZeroByteFileAfterFileCreated() throws IOException {
    fileSystem.createFile(path("hello"));
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    ftpClient.retrieveFile("/hello", outputStream);
    ensure.that(outputStream.toByteArray().length).eq(0);
  }

  public void testBeAbleToDeleteFile() throws IOException {
    fileSystem.createFile(path("hello"));
    fileSystem.deleteFile(path("/hello"));
    ensure.that(ftpClient.listNames().length).eq(0);
  }

  public void testBeAbleToCreateDirectory() throws IOException {
    fileSystem.createDir(path("hello"));
    fileSystem.createDir(path("hello/world"));
    ensure.that(ftpClient.listNames()[0]).eq("hello");
    ensure.that(ftpClient.listNames("hello")[0]).eq("world");
  }

  public void testNotCountFileWhenListingDir() throws IOException {
    fileSystem.createFile(path("hello"));
    ensure.that(fileSystem.list(path("/")).dirs()).isEmpty();
    fileSystem.createDir(path("abc"));
    ensure.that(fileSystem.list(path(".")).dirs()).eq(path("abc"));
  }

  public void testNotCountDirWhenListingFile() throws IOException {
    fileSystem.createDir(path("abc"));
    ensure.that(fileSystem.list(path("/")).files()).isEmpty();
    fileSystem.createFile(path("hello"));
    ensure.that(fileSystem.list(path(".")).files()).eq(path("hello"));
  }

  public void testBeAbleToDeleteDirectory() throws IOException {
    fileSystem.createDir(path("abc"));
    fileSystem.deleteDirectory(path("abc"));
    ensure.that(ftpClient.listNames().length).eq(0);
  }

  public void testBeAbleToMoveFile() throws IOException {
    fileSystem.createFile(path("abc"));
    fileSystem.createDir(path("hello"));
    fileSystem.moveFile(path("abc"), path("hello/abc"));
    ensure.that(ftpClient.listNames()[0]).eq("hello");
    ensure.that(ftpClient.listNames("hello")[0]).eq("abc");
  }

  public void testBeAbleToMoveDirectory() throws IOException {
    fileSystem.createDir(path("abc"));
    fileSystem.createDir(path("hello"));
    fileSystem.moveDirectory(path("abc"), path("hello/abc"));
    ensure.that(ftpClient.listNames()[0]).eq("hello");
    ensure.that(ftpClient.listNames("hello")[0]).eq("abc");
  }

  public void testBeAbleToTellFileLength() throws IOException {
    fileSystem.createFile(path("hello"));
    ensure.that(fileSystem.fileLength(path("hello"))).eq(0);
  }

  public void testBeAbleToDownloadAndUpload() throws IOException {
    OutputStream outputStream = fileSystem.createOutputStream(path("hello"), OutputMode.OVERWRITE);
    outputStream.write(new byte[]{1, 2, 3});
    outputStream.close();
    InputStream inputStream = fileSystem.createInputStream(path("hello"));
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    IOUtils.copy(inputStream, buffer);
    inputStream.close();
    ensure.that(buffer.toByteArray()).eq(new byte[]{1, 2, 3});
  }

  public void testAllowClosingOutputStreamTwice() throws IOException {
    OutputStream outputStream = fileSystem.createOutputStream(path("hello"), OutputMode.OVERWRITE);
    outputStream.write(new byte[]{1, 2, 3});
    outputStream.close();
    outputStream.close();
  }

  public void testAllowClosingInputStreamTwice() throws IOException {
    OutputStream outputStream = fileSystem.createOutputStream(path("hello"), OutputMode.OVERWRITE);
    outputStream.write(new byte[]{1, 2, 3});
    outputStream.close();
    InputStream inputStream = fileSystem.createInputStream(path("hello"));
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    IOUtils.copy(inputStream, buffer);
    inputStream.close();
    inputStream.close();
  }


  public void testFileExistsIsFalseForADirectory() {
    ftpServerFileSystem.add(new DirectoryEntry("/abc"));
    ensure.that(fileSystem.fileExists(path("/abc"))).isFalse();
  }

  public void testDirExistsIsFalseForAFile() {
    ftpServerFileSystem.add(new FileEntry("/hello"));
    ensure.that(fileSystem.dirExists(path("/hello"))).isFalse();
  }

  public void testFileExistsIsFalseForTheRoot() {
    ensure.that(fileSystem.fileExists(path("/"))).isFalse();
  }

  public void testDeleteFileFailsIfTheServerRefuses() {
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.deleteFile(path("/nothere"));
      }
    });
  }

  public void testDeleteDirectoryFailsIfTheServerRefuses() {
    ftpServerFileSystem.add(new FileEntry("/abc/hello"));
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.deleteDirectory(path("/abc"));
      }
    });
    ensure.that(ftpServerFileSystem.exists("/abc/hello")).isTrue();
  }

  public void testCreateDirFailsIfTheServerRefuses() {
    ftpServerFileSystem.add(new DirectoryEntry("/abc"));
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.createDir(path("/abc"));
      }
    });
  }

  public void testMoveFailsIfTheServerRefuses() {
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.moveFile(path("/nothere"), path("/dest"));
      }
    });
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.moveDirectory(path("/nothere"), path("/dest"));
      }
    });
  }

  public void testCreateOutputStreamFailsIfTheServerRefuses() {
    ftpServerFileSystem.add(new DirectoryEntry("/abc"));
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.createOutputStream(path("/abc"), OutputMode.OVERWRITE);
      }
    });
    try {
      fileSystem.createOutputStream(path("/abc"), OutputMode.APPEND);
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause().getMessage()).contains("append");
    }
    failsWithTIoException(new CodeBlock() {
      public void execute() throws Exception {
        fileSystem.createFile(path("/abc"));
      }
    });
  }

  public void testListDoesNotReturnTheSelfAndParentEntries() throws IOException {
    // The test server does not list "." and "..", so this client lists them.
    FTPClient listsDotEntries = new FTPClient() {
      @Override
      public FTPFile[] listFiles(String pathname) {
        return new FTPFile[]{entry(".", FTPFile.DIRECTORY_TYPE), entry("..", FTPFile.DIRECTORY_TYPE),
            entry("child", FTPFile.DIRECTORY_TYPE), entry("file.txt", FTPFile.FILE_TYPE)};
      }
    };
    PathContent content = new FtpFileSystem(listsDotEntries).list(path("/dir"));
    ensure.that(content.dirs()).eq(Collections.singletonList(path("/dir/child")));
    ensure.that(content.files()).eq(Collections.singletonList(path("/dir/file.txt")));
  }

  private static FTPFile entry(String name, int type) {
    FTPFile file = new FTPFile();
    file.setName(name);
    file.setType(type);
    return file;
  }

  private void failsWithTIoException(CodeBlock block) {
    ensure.code(block).throwsException(TIoException.class);
  }

  private TPath path(String pathString) {
    return TPath.parse(pathString);
  }


}
