package clinic.labels;

// A library without a module declaration. Its jar names the automatic module clinic.labels.
public final class LabelPrinter {
  private LabelPrinter() {}
  public static String label(String text) { return "[ " + text + " ]"; }
}
