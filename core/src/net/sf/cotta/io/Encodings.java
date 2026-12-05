package net.sf.cotta.io;

import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

/**
 * Looks up an encoding before a stream opens, so that an unknown encoding
 * fails without truncating the file or leaving a stream open.
 */
final class Encodings {
  private Encodings() {
  }

  static Charset charset(String encoding) throws UnsupportedEncodingException {
    try {
      return Charset.forName(encoding);
    } catch (IllegalArgumentException e) {
      // UnsupportedCharsetException, IllegalCharsetNameException, or a null name
      UnsupportedEncodingException exception = new UnsupportedEncodingException(encoding);
      exception.initCause(e);
      throw exception;
    }
  }
}
