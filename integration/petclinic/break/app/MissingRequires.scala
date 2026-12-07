// error: package clinic.text is declared in module clinic.text, but module clinic.app does not read it
package clinic.app

object MissingRequires {
  def row(value: AnyRef): String = clinic.text.Render.row(value)
}
