package net.sf.cotta.ftp.client.commonsNet;

import net.sf.cotta.TFileNotFoundException;
import net.sf.cotta.TPath;
import net.sf.cotta.ftp.FtpTestCase;
import net.sf.cotta.test.assertion.CodeBlock;
import org.apache.commons.net.ftp.FTPClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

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
}
