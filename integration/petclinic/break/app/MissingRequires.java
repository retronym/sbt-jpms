// error: package clinic.text is declared in module clinic.text, but module clinic.app does not read it
package clinic.app;

class MissingRequiresJ {
  String row(Object value) { return clinic.text.Render.row(value); }
}
