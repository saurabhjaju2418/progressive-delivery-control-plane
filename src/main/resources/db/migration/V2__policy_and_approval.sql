alter table releases add column min_samples integer not null default 100;
alter table releases add column soft_error_rate double precision not null default 0.02;
alter table releases add column hard_error_rate double precision not null default 0.05;
alter table releases add column soft_p95_ms integer not null default 1000;
alter table releases add column hard_p95_ms integer not null default 1500;
alter table releases add column require_approval boolean not null default false;
alter table releases add column pending_approval boolean not null default false;
alter table metric_evaluations add column traffic_percent_after integer not null default 0;
