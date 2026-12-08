package net.sf.cotta;

import net.sf.cotta.test.assertion.CodeBlock;

public class TPathTest extends TestCase {
  public void testNotAllowNullPathString() throws Exception {
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        TPath.parse(null);
      }
    }).throwsException(IllegalArgumentException.class)
        .message().contains("null", "allowed");
  }

  public void testNotAllowEmptyString() throws Exception {
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        TPath.parse("");
      }
    }).throwsException(IllegalArgumentException.class)
        .message().contains("empty", "allowed");
  }

  public void testHaveCurrentWorkingDirectoryIfNotAbsolute() throws Exception {
    TPath path = TPath.parse("test");
    ensure.that(path.parent().lastElementName()).eq(".");
  }

  public void testSupportWindowsNetworkPath() {
    TPath path = TPath.parse("\\\\host\\dir\\file");
    ensure.that(path.lastElementName()).eq("file");
    TPath parent = path.parent();
    ensure.that(parent.lastElementName()).eq("dir");
    TPath host = parent.parent();
    ensure.that(host.lastElementName()).eq("host");
    TPath root = host.parent();
    ensure.that(root.lastElementName()).eq("\\\\");
  }

  public void testPrintAWindowsNetworkPathWithoutASeparatorAfterTheRoot() {
    TPath path = TPath.parse("\\\\host\\dir\\file");
    ensure.that(path.toPathString(PathSeparator.Windows)).eq("\\\\host\\dir\\file");
    ensure.that(path.toPathString()).eq("\\\\host/dir/file");
    ensure.that(TPath.parse(path.toPathString())).eq(path);
    ensure.that(TPath.parse("\\\\host").toPathString()).eq("\\\\host");
    ensure.that(path.parent().parent().parent().toPathString()).eq("\\\\");
  }

  public void testBeAbleToGetHeadElement() throws Exception {
    ensure.that(TPath.parse("c:\\tmp").headElement()).eq("c:");
    ensure.that(TPath.parse("c:/tmp").headElement()).eq("c:");
    ensure.that(TPath.parse("/tmp").headElement()).eq("");
    ensure.that(TPath.parse("./tmp").headElement()).eq(".");
    ensure.that(TPath.parse("tmp").headElement()).eq(".");
    ensure.that(TPath.parse("\\\\tmp").headElement()).eq("\\\\");
  }

  public void testBeAbleToGetLastElementName() throws Exception {
    ensure.that(TPath.parse("c:\\tmp\\cotta\\testDir").lastElementName()).eq("testDir");
    ensure.that(TPath.parse("c:/tmp/cotta/testDir").lastElementName()).eq("testDir");
    ensure.that(TPath.parse("testDir").lastElementName()).eq("testDir");
    ensure.that(TPath.parse("c:").lastElementName()).eq("c:");
    ensure.that(TPath.parse("c:/").lastElementName()).eq("c:");
    ensure.that(TPath.parse("c:\\").lastElementName()).eq("c:");
    ensure.that(TPath.parse("/").lastElementName()).eq("");
  }

  public void testBeAbleToJoinName() throws Exception {
    ensure.that(TPath.parse("c:\\tmp\\cotta\\testDir").join("subDir").lastElementName()).eq("subDir");
    ensure.that(TPath.parse("c:/tmp/cotta/testDir").join("subDir").lastElementName()).eq("subDir");
  }

  public void testBeEqualWithSamePathInformation() throws Exception {
    ensure.that(TPath.parse("c:\\tmp\\cotta\\testDir")).eqWithHash((TPath.parse("c:\\tmp\\cotta\\testDir")));
    ensure.that(TPath.parse("c:\\tmp\\cotta\\testDir")).eqWithHash((TPath.parse("c:/tmp/cotta/testDir")));
  }

  public void testBeAbleToConstructParent() throws Exception {
    ensure.that(TPath.parse("/tmp/one/two").parent()).eq(TPath.parse("/tmp/one"));
  }

  public void testReturnNullParentFromRoot() throws Exception {
    ensure.that(TPath.parse("/").parent()).isNull();
    ensure.that(TPath.parse("C:").parent()).isNull();
  }

  public void testProvideFullPathInToString() throws Exception {
    ensure.that(TPath.parse("/").toString()).eq("/");
    ensure.that(TPath.parse("C:/").toString()).eq("C:");
  }

  public void testConstructPathStringUsingSeperator() throws Exception {
    ensure.that(TPath.parse("/tmp/one/two/").toPathString()).eq("/tmp/one/two");
  }

  public void testKnowWhenCurrentWorkingDirectoryIsUsed() throws Exception {
    ensure.that(TPath.parse("test").parent().lastElementName()).eq(".");
  }

  public void testKnowItsHierarchy() throws Exception {
    TPath pathOne = TPath.parse("/tmp/test/sub");
    TPath pathTwo = TPath.parse("/tmp");
    TPath pathThree = TPath.parse("/test");
    ensure.that(pathOne.isChildOf(pathTwo)).eq(true);
    ensure.that(pathOne.isChildOf(pathThree)).eq(false);
  }

  public void testUnderstandCurrentDirectoryNotation() throws Exception {
    TPath path = TPath.parse("./tmp");
    ensure.that(path.parent().lastElementName()).eq(".");
    ensure.that(path.parent().parent()).isNull();
  }

  public void testJoinAnotherPath() throws Exception {
    TPath pathOne = TPath.parse("/one/two");
    TPath pathTwo = TPath.parse("three/four");
    ensure.that(pathOne.join(pathTwo)).eq(TPath.parse("/one/two/three/four"));
  }

  public void testEndUpWithParentWhenJoinToParentReference() throws Exception {
    TPath path = TPath.parse("/one/two/three/four");
    TPath relativePath = TPath.parse("../../five");
    ensure.that(path.join(relativePath)).eq(TPath.parse("/one/two/five"));
  }

  public void testNotAllowGoingToParentIfCurrentPathIsAbsolute() throws Exception {
    final TPath path = TPath.parse("/one/two");
    final TPath relative = TPath.parse("../../../");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        path.join(relative);
      }
    }).throwsException(IllegalArgumentException.class)
        .message().eq("Cannot normalize </one/two/../../..>");
  }

  public void testResultToParentReferenceIfCurrentPathIsRelative() throws Exception {
    TPath path = TPath.parse("one");
    TPath relative = TPath.parse("../../");
    ensure.that(path.join(relative)).eq(TPath.parse("../"));
  }

  public void testKeepAllParentReferencesWhenRelativePathGoesAboveItsStart() throws Exception {
    TPath current = TPath.parse(".");
    ensure.that(current.join(TPath.parse("../../x"))).eq(TPath.parse("../../x"));
    ensure.that(TPath.parse("one").join(TPath.parse("../../../x"))).eq(TPath.parse("../../x"));
  }

  public void testAppendAnotherPath() throws Exception {
    TPath pathOne = TPath.parse("/one/two");
    TPath pathTwo = TPath.parse("three/four");
    ensure.that(pathOne.append(pathTwo)).eq(TPath.parse("/one/two/three/four"));
  }

  public void testAppendWillNotStripCurrentDirElements() throws Exception {
    TPath pathOne = TPath.parse("/one/two/./.");
    TPath pathTwo = TPath.parse("././three/four/./.");
    ensure.that(pathOne.append(pathTwo)).eq(TPath.parse("/one/two/./././three/four/./."));
  }

  public void testJoinWillStripCurrentDirElements() throws Exception {
    TPath pathOne = TPath.parse("/one/two/./.");
    TPath pathTwo = TPath.parse("././three/four/./.");
    ensure.that(pathOne.join(pathTwo)).eq(TPath.parse("/one/two/three/four"));
  }

  public void testAbsolutePath() throws Exception {
    ensure.that(TPath.parse("/one/two").isRelative()).eq(false);
    ensure.that(TPath.parse("c:/one/two").isRelative()).eq(false);
    ensure.that(TPath.parse("c:\\one\\two").isRelative()).eq(false);
    ensure.that(TPath.parse("\\\\one\\two").isRelative()).eq(false);
  }

  public void testKnowRelativePath() throws Exception {
    ensure.that(TPath.parse("./one/two").isRelative()).eq(true);
    ensure.that(TPath.parse("one/two").isRelative()).eq(true);
    ensure.that(TPath.parse(".\\one\\two").isRelative()).eq(true);
    ensure.that(TPath.parse("one\\two").isRelative()).eq(true);
  }

  public void testBeAbleToDeriveRelativePath() throws Exception {
    TPath path = TPath.parse("/one/two/three");
    TPath result = path.pathFrom(TPath.parse("/one"));
    ensure.that(result).eq(TPath.parse("two/three"));
  }

  public void testBeAbleToDeriveRelativePathWithoutAllCommonElements() throws Exception {
    TPath path = TPath.parse("/one/two/three/dir1/four/five");
    TPath result = path.pathFrom(TPath.parse("/one/two/three/dir2/four"));
    ensure.that(result).eq(TPath.parse("../../dir1/four/five"));
  }

  public void testBeAbleToDeriveRelativePathWithNoCommonElements() throws Exception {
    TPath path = TPath.parse("/one/two/three");
    TPath result = path.pathFrom(TPath.parse("/four/five/six/seven"));
    ensure.that(result).eq(TPath.parse("../../../../one/two/three"));
  }

  public void testDeriveRelativePathFromSubpath() throws Exception {
    TPath subpath = TPath.parse("zero/one/two/three").subpath(1);
    TPath result = subpath.pathFrom(TPath.parse("one"));
    ensure.that(result).eq(TPath.parse("two/three"));
  }

  public void testNotMixRelativePathAndAbsolutePathForCalculatingRelativePath() throws Exception {
    final TPath absolutePath = TPath.parse("/absolute/path");
    final TPath relativePath = TPath.parse("./relative/path");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        absolutePath.pathFrom(relativePath);
      }
    }).throwsException(IllegalArgumentException.class);
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        relativePath.pathFrom(absolutePath);
      }
    }).throwsException(IllegalArgumentException.class);
  }

  public void testNotDeriveARelativePathBetweenDifferentRoots() throws Exception {
    final TPath onC = TPath.parse("c:/one");
    final TPath onD = TPath.parse("d:/two");
    final TPath onNetwork = TPath.parse("\\\\host\\one");
    final TPath onRoot = TPath.parse("/one");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        onC.pathFrom(onD);
      }
    }).throwsException(IllegalArgumentException.class);
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        onRoot.pathFrom(onNetwork);
      }
    }).throwsException(IllegalArgumentException.class);
  }

  public void testDeriveARelativePathOnTheSameDrive() throws Exception {
    ensure.that(TPath.parse("c:/one/two").pathFrom(TPath.parse("c:/one/three"))).eq(TPath.parse("../two"));
    ensure.that(TPath.parse("C:/one/two").pathFrom(TPath.parse("c:/one/three"))).eq(TPath.parse("../two"));
  }

  public void testDeriveARelativePathOnlyOnTheSameNetworkShare() throws Exception {
    ensure.that(TPath.parse("\\\\host\\share\\a").pathFrom(TPath.parse("\\\\host\\share\\b")))
        .eq(TPath.parse("../a"));
    ensure.that(TPath.parse("\\\\HOST\\share\\a").pathFrom(TPath.parse("\\\\host\\share\\b")))
        .eq(TPath.parse("../a"));
    ensure.that(TPath.parse("\\\\host\\SHARE\\a").pathFrom(TPath.parse("\\\\host\\share\\b")))
        .eq(TPath.parse("../a"));
    final TPath onShare = TPath.parse("\\\\host\\share\\a");
    final TPath onOtherHost = TPath.parse("\\\\other\\share\\b");
    final TPath onOtherShare = TPath.parse("\\\\host\\other\\b");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        onShare.pathFrom(onOtherHost);
      }
    }).throwsException(IllegalArgumentException.class);
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        onShare.pathFrom(onOtherShare);
      }
    }).throwsException(IllegalArgumentException.class);
  }

  public void testNotDeriveARelativePathForAnAbsolutePathAboveItsRoot() throws Exception {
    final TPath aboveRoot = TPath.parse("/../a");
    final TPath base = TPath.parse("/b");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        aboveRoot.pathFrom(base);
      }
    }).throwsException(IllegalArgumentException.class);
  }

  public void testNormalizeBothPathsBeforeDerivingARelativePath() throws Exception {
    ensure.that(TPath.parse("a/b").pathFrom(TPath.parse("a/x/../c"))).eq(TPath.parse("../b"));
    ensure.that(TPath.parse("/a/x/../b").pathFrom(TPath.parse("/a/./c"))).eq(TPath.parse("../b"));
  }

  public void testDeriveARelativePathWithLeadingParentReferences() throws Exception {
    ensure.that(TPath.parse("../a").pathFrom(TPath.parse("b"))).eq(TPath.parse("../../a"));
    ensure.that(TPath.parse("../a").pathFrom(TPath.parse("../b"))).eq(TPath.parse("../a"));
  }

  public void testNotDeriveARelativePathFromAPathThatGoesUpFurther() throws Exception {
    final TPath path = TPath.parse("a");
    final TPath base = TPath.parse("../b");
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        path.pathFrom(base);
      }
    }).throwsException(IllegalArgumentException.class);
  }

  public void testCompare() {
    TPath a = TPath.parse("/a");
    TPath b = TPath.parse("/b");
    ensure.that(a.compareTo(b)).eq("a".compareTo("b"));
  }

  public void testCompareChecksAllElements() {
    TPath a = TPath.parse("/one/two/a");
    TPath b = TPath.parse("/one/two/b");
    ensure.that(a.compareTo(b)).eq("a".compareTo("b"));
  }

  public void testCompareIsConsistentWithEqualsForDifferentHeads() {
    TPath absolute = TPath.parse("/a");
    TPath relative = TPath.parse("./a");
    ensure.that(absolute.equals(relative)).eq(false);
    ensure.that(absolute.compareTo(relative) == 0).eq(false);
    ensure.that(Integer.signum(absolute.compareTo(relative))).eq(-Integer.signum(relative.compareTo(absolute)));
  }

  public void testElementAtOnSubpath() {
    TPath subpath = TPath.parse("/a/b/c").subpath(1);
    ensure.that(subpath.elementAt(0)).eq("b");
    ensure.that(subpath.elementAt(1)).eq("c");
  }

  public void testElementAtOutOfRange() {
    final TPath subpath = TPath.parse("/a/b/c").subpath(0, 2);
    ensure.that(new CodeBlock() {
      public void execute() throws Exception {
        subpath.elementAt(2);
      }
    }).throwsException(ArrayIndexOutOfBoundsException.class);
  }

  public void testSubpathWith1Arg() {
    TPath path = TPath.parse("one/two");
    TPath subpath = path.subpath(1);
    ensure.that(subpath.toElementArray()).eq("two");
    ensure.that(subpath.toElementArray()[0]).sameAs(path.toElementArray()[1]);
  }

  public void testSubpathWith2Args() {
    TPath path = TPath.parse("one/two/three");
    TPath subpath = path.subpath(1, 3);
    ensure.that(subpath.toElementArray()).eq("two", "three");
    ensure.that(subpath.toElementArray()[0]).sameAs(path.toElementArray()[1]);

    subpath = path.subpath(0, 2);
    ensure.that(subpath.toElementArray()).eq("one", "two");
    ensure.that(subpath.toElementArray()[0]).sameAs(path.toElementArray()[0]);
  }

  public void testSubpathHash() {
    TPath path = TPath.parse("one/two");
    TPath subpath = path.subpath(1);
    TPath expected = TPath.parse("two");
    ensure.that(subpath).eqWithHash(expected);

    subpath = path.subpath(1, 2);
    // (same expected)
    ensure.that(subpath).eqWithHash(expected);

    subpath = path.subpath(0, 1);
    expected = TPath.parse("one");
    ensure.that(subpath).eqWithHash(expected);
  }

  public void testSubpathParent() {
    TPath path = TPath.parse("one/two/three");
    ensure.that(path.subpath(1).parent()).eq(TPath.parse("two"));
    ensure.that(path.subpath(0, 2).parent()).eq(TPath.parse("one"));
  }

  public void testSubpathSubpath() {
    TPath path = TPath.parse("one/two/three");
    ensure.that(path.subpath(1).subpath(0, 1)).eq(TPath.parse("two"));
    ensure.that(path.subpath(0, 2).subpath(1)).eq(TPath.parse("two"));
  }

  public void testSubpathJoin1Element() {
    TPath path = TPath.parse("one/two/three");
    TPath subpath = path.subpath(1);
    TPath joined = subpath.join("four");
    ensure.that(joined.toElementArray()).eq("two", "three", "four");

    subpath = path.subpath(0, 2);
    joined = subpath.join("four");
    ensure.that(joined.toElementArray()).eq("one", "two", "four");
  }

  public void testSubpathJoinPath() {
    TPath leftPath = TPath.parse("./one/two/three");
    TPath rightPath = TPath.parse("./four/five");
    TPath leftSubpath = leftPath.subpath(1);
    TPath joined = leftSubpath.join(rightPath);
    ensure.that(joined.toElementArray()).eq("two", "three", "four", "five");

    leftSubpath = leftPath.subpath(0, 2);
    joined = leftSubpath.join(rightPath);
    ensure.that(joined.toElementArray()).eq("one", "two", "four", "five");
  }

  public void testPathJoinSubpath() {
    TPath leftPath = TPath.parse("./one/two");
    TPath rightPath = TPath.parse("./three/four/five");
    TPath rightSubpath = rightPath.subpath(1);
    TPath joined = leftPath.join(rightSubpath);
    ensure.that(joined.toElementArray()).eq("one", "two", "four", "five");

    rightSubpath = rightPath.subpath(0, 2);
    joined = leftPath.join(rightSubpath);
    ensure.that(joined.toElementArray()).eq("one", "two", "three", "four");
  }

  public void testRootPathReturnsRootPath() {
    TPath path = TPath.parse("/root/one/two");
    ensure.that(path.root()).eq(TPath.parse("/"));
  }

  public void testRootPathReturnsRootPathForDriveLetter() {
    TPath path = TPath.parse("C:/root/one/two");
    ensure.that(path.root()).eq(TPath.parse("C:/"));
  }

  public void testRootPathRetursSelf() {
    TPath path = TPath.parse("/");
    ensure.that(path.root()).eq(path);
    ensure.that(path.root()).sameAs(path);
  }

  public void testTrim() {
    TPath path = TPath.parse("one/two");
    ensure.that(path.trim()).sameAs(path);

    path = TPath.parse("one/./two");;
    ensure.that(path.trim()).sameAs(path);

    path = TPath.parse("./one/two");;
    ensure.that(path.trim().toElementArray()).eq("one", "two");

    path = TPath.parse("././one/two");;
    ensure.that(path.trim().toElementArray()).eq("one", "two");

    path = TPath.parse("one/two/.");
    ensure.that(path.trim().toElementArray()).eq("one", "two");

    path = TPath.parse("one/two/./.");
    ensure.that(path.trim().toElementArray()).eq("one", "two");
  }

  public void testTrimKeepsTheRootOfAnAbsolutePath() {
    TPath trimmed = TPath.parse("/./one/two").trim();
    ensure.that(trimmed.isRelative()).eq(false);
    ensure.that(trimmed.toPathString()).eq("/one/two");
    ensure.that(trimmed).eq(TPath.parse("/one/two"));
  }

  public void testIntern() {
    TPath path = TPath.parse("one/two/three");
    ensure.that(path.intern()).sameAs(path);
    ensure.that(path.subpath(1).intern().toElementArray()).eq("two", "three");
    ensure.that(path.subpath(0, 2).intern().toElementArray()).eq("one", "two");
  }
}
