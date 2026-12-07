package clinic.owners.spi

import clinic.model.{Owner, Visit}
import clinic.owners.OwnerDirectory

/** Where visits are kept, next to the owners. Only clinic.visits may write to it. */
trait VisitLog {
  def record(visit: Visit): Unit
  def history(owner: Owner): List[Visit]
}

object VisitLog {
  def of(directory: OwnerDirectory): VisitLog = directory match {
    case log: VisitLog => log
    case other         => throw new IllegalArgumentException(s"$other keeps no visits")
  }
}
