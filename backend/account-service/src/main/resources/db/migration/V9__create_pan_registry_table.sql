-- Stands in for the tax department's service. Rows are added by hand for testing.
CREATE TABLE pan_registry (
                              pan          VARCHAR(10)  PRIMARY KEY,
                              holder_name  VARCHAR(160) NOT NULL
);