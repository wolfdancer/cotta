package net.sf.cotta.ftp.client.commonsNet;

import net.sf.cotta.TPath;
import net.sf.cotta.TFileNotFoundException;
import net.sf.cotta.ftp.FtpClient;
import net.sf.cotta.ftp.FtpFile;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;

import java.io.*;
import java.net.URI;

public final class CommonsNetFtpClient implements FtpClient {

  private FTPClient ftpClient;

  public CommonsNetFtpClient(FTPClient ftpClient) {
    this.ftpClient = ftpClient;
  }

  public final FtpFile[] list(TPath path) throws IOException {
    FTPFile[] rawFtpFiles = ftpClient.listFiles(path.toPathString());
    FtpFile[] ftpFiles = new FtpFile[rawFtpFiles.length];
    for (int i = 0; i < rawFtpFiles.length; i++) {
      FTPFile rawFtpFile = rawFtpFiles[i];
      ftpFiles[i] = new CommonsNetFtpFile(path.join(rawFtpFile.getName()), rawFtpFile);
    }
    return ftpFiles;
  }

  public final OutputStream store(TPath path) throws IOException {
    ftpClient.setFileType(FTPClient.BINARY_FILE_TYPE);
    return wrapOutputStream("store", path, ftpClient.storeFileStream(path.toPathString()));
  }

  public final void delete(TPath path) throws IOException {
    check(ftpClient.deleteFile(path.toPathString()), "delete", path);
  }

  public final void removeDirectory(TPath path) throws IOException {
    check(ftpClient.removeDirectory(path.toPathString()), "remove directory", path);
  }

  public final void makeDirectory(TPath path) throws IOException {
    check(ftpClient.makeDirectory(path.toPathString()), "make directory", path);
  }

  public final void rename(TPath source, TPath destination) throws IOException {
    check(ftpClient.rename(source.toPathString(), destination.toPathString()),
        "rename to <" + destination.toPathString() + ">", source);
  }

  public final InputStream retrieve(TPath path) throws IOException {
    ftpClient.setFileType(FTPClient.BINARY_FILE_TYPE);
    InputStream inputStream = ftpClient.retrieveFileStream(path.toPathString());
    if (inputStream == null) {
      throw new TFileNotFoundException(path);
    }
    return wrapInputStream(inputStream);
  }

  public final OutputStream append(TPath path) throws IOException {
    ftpClient.setFileType(FTPClient.BINARY_FILE_TYPE);
    return wrapOutputStream("append", path, ftpClient.appendFileStream(path.toPathString()));
  }

  /**
   * Commons Net reports a refused command as false, not as an exception.
   */
  private void check(boolean succeeded, String action, TPath path) throws IOException {
    if (!succeeded) {
      throw failure(action, path);
    }
  }

  private IOException failure(String action, TPath path) {
    String reply = ftpClient.getReplyString();
    return new IOException("FTP " + action + " failed for <" + path.toPathString() + ">"
        + (reply == null ? "" : ": " + reply.trim()));
  }

  private InputStream wrapInputStream(InputStream inputStream) {
    // A reader may close before the end of the file. The server then aborts the
    // transfer, which is not an error for the reader, so closing does not report it.
    final PendingCommandTerminator terminator = new PendingCommandTerminator(ftpClient, false);
    return new FilterInputStream(inputStream) {
      public void close() throws IOException {
        try {
          super.close();
        } finally {
          terminator.terminate();
        }
      }
    };
  }

  private OutputStream wrapOutputStream(String action, TPath path, OutputStream outputStream) throws IOException {
    if (outputStream == null) {
      throw failure(action, path);
    }
    // A failed transfer means the server did not get the whole file, so closing reports it.
    final PendingCommandTerminator terminator = new PendingCommandTerminator(ftpClient, true);
    // In binary mode Commons Net gives the socket stream without a buffer. The buffer, and
    // passing each array on whole, keep the upload from sending one byte at a time.
    return new FilterOutputStream(new BufferedOutputStream(outputStream)) {
      public void write(byte[] b, int off, int len) throws IOException {
        out.write(b, off, len);
      }

      public void close() throws IOException {
        try {
          super.close();
        } finally {
          terminator.terminate();
        }
      }
    };
  }

  private class PendingCommandTerminator {
    private final FTPClient ftpClient;
    private final boolean reportFailure;
    private boolean terminated;

    public PendingCommandTerminator(FTPClient ftpClient, boolean reportFailure) {
      this.ftpClient = ftpClient;
      this.reportFailure = reportFailure;
    }

    public void terminate() throws IOException {
      if (!this.terminated) {
        this.terminated = true;
        if (!ftpClient.completePendingCommand() && reportFailure) {
          String reply = ftpClient.getReplyString();
          throw new IOException("FTP transfer failed" + (reply == null ? "" : ": " + reply.trim()));
        }
      }
    }
  }
}
