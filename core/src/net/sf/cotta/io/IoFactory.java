package net.sf.cotta.io;

import net.sf.cotta.TIoException;
import net.sf.cotta.TPath;

import java.io.*;
import java.nio.channels.FileChannel;

/**
 * IoFactory used to create I/O objects
 *
 * @deprecated use InputFactory or OutputFactory
 */
@SuppressWarnings({"deprecation"})
@Deprecated
public class IoFactory {
  private StreamFactory streamFactory;
  private String defaultEncoding;

  public IoFactory(StreamFactory streamFactory) {
    this(streamFactory, null);
  }

  public IoFactory(StreamFactory streamFactory, String defaultEncoding) {
    this.streamFactory = streamFactory;
    this.defaultEncoding = defaultEncoding;
  }

  public InputStream inputStream() throws TIoException {
    return streamFactory.inputStream();
  }

  public OutputStream outputStream(OutputMode mode) throws TIoException {
    return streamFactory.outputStream(mode);
  }

  /**
   * Create a Reader using the default encoding
   *
   * @return a Reader with the default encoding
   * @throws TIoException for any IO error
   */
  public Reader reader() throws TIoException {
    return defaultEncoding == null ?
        new InputStreamReader(inputStream()) :
        reader(defaultEncoding);
  }

  /**
   * Create a Reader using the provided encoding
   *
   * @param encoding encoding for the reader
   * @return Reader with specified encoding
   * @throws TIoException if any IOException thrown
   */
  public Reader reader(String encoding) throws TIoException {
    try {
      // Look up the encoding first, so that a failure leaves no stream open.
      java.nio.charset.Charset charset = Encodings.charset(encoding);
      return new InputStreamReader(inputStream(), charset);
    } catch (UnsupportedEncodingException e) {
      throw new TIoException(streamFactory.path(), "Encoding not supported:" + encoding, e);
    }
  }

  public BufferedReader bufferedReader() throws TIoException {
    return new BufferedReader(reader());
  }

  public LineNumberReader lineNumberReader() throws TIoException {
    return new LineNumberReader(reader());
  }

  public Writer writer(OutputMode mode) throws TIoException {
    return defaultEncoding == null ?
        new OutputStreamWriter(outputStream(mode)) :
        writer(mode, defaultEncoding);
  }

  public Writer writer(OutputMode mode, String encoding) throws TIoException {
    try {
      // Look up the encoding first: opening an output stream truncates the file.
      java.nio.charset.Charset charset = Encodings.charset(encoding);
      return new OutputStreamWriter(outputStream(mode), charset);
    } catch (UnsupportedEncodingException e) {
      throw new TIoException(streamFactory.path(), "Encoding not supported:" + encoding, e);
    }
  }

  public BufferedWriter bufferedWriter(OutputMode mode) throws TIoException {
    return new BufferedWriter(writer(mode));
  }

  public PrintWriter printWriter(OutputMode mode) throws TIoException {
    // through writer(mode), so that the print writer uses the default encoding
    return new PrintWriter(bufferedWriter(mode));
  }

  public TPath path() {
    return streamFactory.path();
  }

  public FileChannel inputChannel() throws TIoException {
    return streamFactory.inputChannel();
  }
}
