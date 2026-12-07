module clinic.reporting {
  requires transitive clinic.model;
  requires transitive clinic.billing;
  requires clinic.text;
  requires static clinic.labels;
  exports clinic.reporting;
  opens clinic.reporting.rows to clinic.text;
}
