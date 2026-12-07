package net.sf.cotta.ftp.client.commonsNet;

import net.sf.cotta.TFileNotFoundException;
import net.sf.cotta.TPath;
import net.sf.cotta.ftp.FtpTestCase;
import net.sf.cotta.test.assertion.CodeBlock;
import org.apache.commons.net.ftp.FTPClient;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class CommonsNetFtpClientTest extends FtpTestCase {
  public void testRetrieveInputStream() throws IOException {
    final CommonsNetFtpClient netFtpClient = new CommonsNetFtpClient(ftpClient);
    ensure.code(new CodeBlock() {
      public void execute() throws Exception {
        netFtpClient.retrieve(TPath.parse("nothere"));
      }
    }).throwsException(TFileNotFoundException.class);
  }

  public void testClosingAStreamFailsIfTheServerReportsTheTransferFailed() throws IOException {
    // The test server cannot fail a transfer, so this client reports a failed one.
    FTPClient failingTransfer = new FTPClient() {
      @Override
      public boolean setFileType(int fileType) {
        return true;
      }

      @Override
      public OutputStream storeFileStream(String remote) {
        return new ByteArrayOutputStream();
      }

      @Override
      public boolean completePendingCommand() {
        return false;
      }

      @Override
      public String getReplyString() {
        return "451 Transfer aborted\r\n";
      }
    };
    final OutputStream outputStream = new CommonsNetFtpClient(failingTransfer).store(TPath.parse("/hello"));
    outputStream.write(new byte[]{1, 2, 3});
    ensure.code(new CodeBlock() {
      public void execute() throws Exception {
        outputStream.close();
      }
    }).throwsException(IOException.class).message().contains("451 Transfer aborted");
    // A second close does not ask the server again.
    outputStream.close();
  }

  public void testUploadDoesNotWriteOneByteAtATime() throws IOException {
    final int[] singleByteWrites = {0};
    final ByteArrayOutputStream received = new ByteArrayOutputStream();
    // Commons Net gives an unbuffered socket stream in binary mode; this one counts the writes.
    final OutputStream socket = new OutputStream() {
      public void write(int b) {
        singleByteWrites[0]++;
        received.write(b);
      }

      public void write(byte[] b, int off, int len) {
        received.write(b, off, len);
      }
    };
    FTPClient client = new FTPClient() {
      @Override
      public boolean setFileType(int fileType) {
        return true;
      }

      @Override
      public OutputStream storeFileStream(String remote) {
        return socket;
      }

      @Override
      public boolean completePendingCommand() {
        return true;
      }
    };
    OutputStream outputStream = new CommonsNetFtpClient(client).store(TPath.parse("/hello"));
    byte[] content = new byte[1000];
    for (int i = 0; i < content.length; i++) {
      content[i] = (byte) i;
    }
    outputStream.write(content);
    outputStream.write(7);
    outputStream.close();
    ensure.that(singleByteWrites[0]).eq(0);
    byte[] expected = Arrays.copyOf(content, content.length + 1);
    expected[content.length] = 7;
    ensure.that(Arrays.equals(received.toByteArray(), expected)).eq(true);
  }

  public void testClosingAnInputStreamEarlyDoesNotFail() throws IOException {
    // When a reader closes before the end of the file, the server aborts the transfer.
    FTPClient abortedTransfer = new FTPClient() {
      @Override
      public boolean setFileType(int fileType) {
        return true;
      }

      @Override
      public InputStream retrieveFileStream(String remote) {
        return new ByteArrayInputStream(new byte[]{1, 2, 3});
      }

      @Override
      public boolean completePendingCommand() {
        return false;
      }
    };
    InputStream inputStream = new CommonsNetFtpClient(abortedTransfer).retrieve(TPath.parse("/hello"));
    ensure.that(inputStream.read()).eq(1);
    inputStream.close();
  }
}
