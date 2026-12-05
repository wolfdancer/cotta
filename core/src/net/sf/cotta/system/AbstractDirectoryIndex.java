package net.sf.cotta.system;

import net.sf.cotta.PathSeparator;
import net.sf.cotta.TIoException;
import net.sf.cotta.TPath;
import net.sf.cotta.memory.ListingOrder;

import java.util.List;

public abstract class AbstractDirectoryIndex<F extends FileContent> implements DirectoryIndex<F> {

  private final PathSeparator separator;
  private final ListingOrder order;
  protected ContentManager<F> contentManager;

  protected AbstractDirectoryIndex(ContentManager<F> contentManager) {
    this(PathSeparator.Unix, ListingOrder.NULL, contentManager);
  }

  protected AbstractDirectoryIndex(PathSeparator separator, ListingOrder order, ContentManager<F> contentManager) {
    this.separator = separator;
    this.order = order;
    this.contentManager = contentManager;
  }

  public final String pathString(TPath path) {
    return path.toPathString(separator);
  }

  public final int compare(TPath path1, TPath path2) {
    return path1.compareTo(path2);
  }

  public final boolean equals(TPath path1, TPath path2) {
    return path1.equals(path2);
  }

  public final int hashCode(TPath path) {
    return path.hashCode();
  }

  protected final void sort(List<TPath> paths) {
    order.sort(paths);
  }

  protected final void validateBeforeCreateFile(TPath path) throws TIoException {
    if (dirExists(path)) {
      throw new TIoException(path, "already exists as a directory");
    }
    // A real file system does not create a file that exists, so keep its content.
    if (fileExists(path)) {
      throw new TIoException(path, "already exists");
    }
  }

  protected final void validateBeforeCreateDir(TPath path) throws TIoException {
    if (dirExists(path)) {
      throw new IllegalArgumentException(path.toPathString() + " already exists");
    }
    if (fileExists(path)) {
      throw new TIoException(path, "already exists as a file");
    }
    TPath root = path.root();
    if (!dirExists(root)) {
      throw new IllegalStateException("The root of path of <" + path + "> does not exist:<" + root + ">");
    }
  }

  /**
   * A move needs the destination's parent directory, as a rename does on a real file system.
   * The check runs before the move changes anything, so a failed move keeps the source.
   */
  protected final void validateDestinationParent(TPath destination) throws TIoException {
    TPath parent = destination.parent();
    if (parent == null || !dirExists(parent)) {
      throw new TIoException(destination, "parent needs to be created first");
    }
  }

  /**
   * A directory cannot move to itself or into its own subtree, as on a real file system.
   */
  protected final void validateDirectoryDestination(TPath source, TPath destination) throws TIoException {
    if (destination.equals(source) || destination.isChildOf(source)) {
      throw new TIoException(destination, "cannot move a directory into itself");
    }
    validateDestinationParent(destination);
  }
}
