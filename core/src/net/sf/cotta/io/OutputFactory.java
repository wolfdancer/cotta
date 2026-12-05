package net.sf.cotta.io;

import net.sf.cotta.TIoException;
import net.sf.cotta.TPath;

import java.io.*;

public class OutputFactory {
  private OutputStreamFactory streamFactory;
  private String defaultEncoding;

  public OutputFactory(OutputStreamFactory streamFactory, String defaultEncoding) {
    this.streamFactory = streamFactory;
    this.defaultEncoding = defaultEncoding;
  }

  public OutputStream outputStream() throws TIoException {
    return streamFactory.outputStream();
  }

  public Writer writer() throws TIoException {
    return defaultEncoding == null ?
        new OutputStreamWriter(outputStream()) :
        writer(defaultEncoding);
  }

  public Writer writer(String encoding) throws TIoException {
    try {
      // Look up the encoding first: opening an output stream truncates the file.
      java.nio.charset.Charset charset = Encodings.charset(encoding);
      return new OutputStreamWriter(outputStream(), charset);
    } catch (UnsupportedEncodingException e) {
      throw new TIoException(streamFactory.path(), "Encoding not supported:" + encoding, e);
    }
  }

  public BufferedWriter bufferedWriter() throws TIoException {
    return new BufferedWriter(writer());
  }

  public PrintWriter printWriter() throws TIoException {
    // through writer(), so that the print writer uses the default encoding
    return new PrintWriter(bufferedWriter());
  }

  public TPath path() {
    return streamFactory.path();
  }
}
