"""Stage 8: Feast Entities & Feature Views preventing training-serving skew."""
from datetime import timedelta
from feast import Entity, FeatureView, Field, FileSource
from feast.types import Float32, Int64

employee = Entity(name="employee_id", join_keys=["employee_id"])
vendor = Entity(name="vendor_id", join_keys=["vendor_id"])
approver = Entity(name="approver_id", join_keys=["approver_id"])

gold_source = FileSource(
    name="gold_features_source",
    path="../data/gold/features.parquet",
    timestamp_field="claim_date",
)

employee_behaviour_fv = FeatureView(
    name="employee_behaviour",
    entities=[employee],
    ttl=timedelta(days=90),
    schema=[
        Field(name="emp_prior_count", dtype=Int64),
        Field(name="emp_prior_sum", dtype=Float32),
        Field(name="ratio_to_cat_median", dtype=Float32),
    ],
    online=True,
    source=gold_source,
)

vendor_risk_fv = FeatureView(
    name="vendor_risk",
    entities=[vendor],
    ttl=timedelta(days=365),
    schema=[
        Field(name="vendor_distinct_employees", dtype=Int64),
        Field(name="is_ghost_vendor", dtype=Int64),
    ],
    online=True,
    source=gold_source,
)
