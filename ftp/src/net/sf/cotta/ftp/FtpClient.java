package net.sf.cotta.ftp;

import net.sf.cotta.TPath;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;

public interface FtpClient {

  FtpFile[] list(TPath path) throws IOException;

  OutputStream store(TPath path) throws IOException;

  /**
   * Deletes a file.
   */
  void delete(TPath path) throws IOException;

  /**
   * Removes an empty directory. FTP servers refuse to delete a directory with the
   * command that deletes a file, so a client should send the remove-directory command.
   * The default calls {@link #delete(TPath)}, as this interface did before it had this method.
   */
  default void removeDirectory(TPath path) throws IOException {
    delete(path);
  }

  void makeDirectory(TPath path) throws IOException;

  void rename(TPath source, TPath destination) throws IOException;

  InputStream retrieve(TPath path) throws IOException;

  OutputStream append(TPath path) throws IOException;
}
