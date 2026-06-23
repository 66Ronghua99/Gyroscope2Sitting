# Recording Analysis Evidence

Generated from `artifacts/recordings/*.csv`. The first two files are treated as computer-operation-on-desk recordings; the latest file is treated as no-contact idle baseline. Start/end tap artifacts are excluded from primary metrics by trimming 3000 ms at both ends.

## Recording Summary

| file                               | condition            | sensor         |   rows |   duration_s |   median_period_ms |   median_hz |
|:-----------------------------------|:---------------------|:---------------|-------:|-------------:|-------------------:|------------:|
| sensor-recording-1782135515933.csv | computer_operation_1 | accelerometer  |   2191 |       44.464 |                 20 |          50 |
| sensor-recording-1782135515933.csv | computer_operation_1 | gyroscope      |   2191 |       44.464 |                 20 |          50 |
| sensor-recording-1782135515933.csv | computer_operation_1 | magnetic_field |   2191 |       44.464 |                 20 |          50 |
| sensor-recording-1782135576828.csv | computer_operation_2 | accelerometer  |   2578 |       52.321 |                 20 |          50 |
| sensor-recording-1782135576828.csv | computer_operation_2 | gyroscope      |   2578 |       52.321 |                 20 |          50 |
| sensor-recording-1782135576828.csv | computer_operation_2 | magnetic_field |   2578 |       52.321 |                 20 |          50 |
| sensor-recording-1782135676902.csv | idle_no_contact      | accelerometer  |   1305 |       26.491 |                 20 |          50 |
| sensor-recording-1782135676902.csv | idle_no_contact      | gyroscope      |   1305 |       26.491 |                 20 |          50 |
| sensor-recording-1782135676902.csv | idle_no_contact      | magnetic_field |   1306 |       26.491 |                 20 |          50 |


## Trimmed Middle Segment Metrics

| file                               | condition            | sensor         |   samples |   hp_energy_rms |   hp_energy_median |   hp_energy_p95 |   raw_detrended_rms |
|:-----------------------------------|:---------------------|:---------------|----------:|----------------:|-------------------:|----------------:|--------------------:|
| sensor-recording-1782135515933.csv | computer_operation_1 | accelerometer  |      1895 |      0.019178   |        0.014399    |      0.0355647  |          0.019283   |
| sensor-recording-1782135576828.csv | computer_operation_2 | accelerometer  |      2282 |      0.0185852  |        0.0115832   |      0.0370899  |          0.0187781  |
| sensor-recording-1782135676902.csv | idle_no_contact      | accelerometer  |      1009 |      0.00793173 |        0.00697482  |      0.0127151  |          0.0081217  |
| sensor-recording-1782135515933.csv | computer_operation_1 | gyroscope      |      1895 |      0.00222264 |        0.00151806  |      0.00432244 |          0.00231149 |
| sensor-recording-1782135576828.csv | computer_operation_2 | gyroscope      |      2282 |      0.00202201 |        0.00129023  |      0.00387189 |          0.00210062 |
| sensor-recording-1782135676902.csv | idle_no_contact      | gyroscope      |      1010 |      0.00103819 |        0.000902209 |      0.00169698 |          0.00113639 |
| sensor-recording-1782135515933.csv | computer_operation_1 | magnetic_field |      1895 |      0.870997   |        0.624217    |      1.59241    |          0.954862   |
| sensor-recording-1782135576828.csv | computer_operation_2 | magnetic_field |      2282 |      0.850398   |        0.621667    |      1.54081    |          0.908968   |
| sensor-recording-1782135676902.csv | idle_no_contact      | magnetic_field |      1010 |      0.895221   |        0.656588    |      1.69029    |          0.999506   |


## 2s Window Active/Idle Separation

| sensor         | feature          |   active_windows |   idle_windows |   active_median |   idle_median |   median_ratio_active_over_idle |   active_min |   active_max |    idle_min |   idle_max |   best_balanced_accuracy_tiny_dataset |   threshold |   tp_active_windows |   fn_active_windows |   tn_idle_windows |   fp_idle_windows |
|:---------------|:-----------------|-----------------:|---------------:|----------------:|--------------:|--------------------------------:|-------------:|-------------:|------------:|-----------:|--------------------------------------:|------------:|--------------------:|--------------------:|------------------:|------------------:|
| accelerometer  | hp_energy_rms    |               42 |             10 |      0.0180682  |   0.00786449  |                        2.29744  |  0.00786224  |   0.0332685  | 0.00764401  | 0.00844166 |                              0.988095 |  0.00844166 |                  41 |                   1 |                10 |                 0 |
| accelerometer  | hp_energy_p95    |               42 |             10 |      0.0290599  |   0.012693    |                        2.28944  |  0.0131306   |   0.081788   | 0.0114647   | 0.0132388  |                              0.988095 |  0.0132388  |                  41 |                   1 |                10 |                 0 |
| accelerometer  | hp_energy_median |               42 |             10 |      0.0131746  |   0.00695768  |                        1.89353  |  0.00658364  |   0.0224758  | 0.00653125  | 0.00773359 |                              0.952381 |  0.00773359 |                  38 |                   4 |                10 |                 0 |
| gyroscope      | hp_energy_rms    |               42 |             10 |      0.00186173 |   0.00103194  |                        1.8041   |  0.00102879  |   0.00452486 | 0.00089037  | 0.00112942 |                              0.952381 |  0.00112942 |                  38 |                   4 |                10 |                 0 |
| gyroscope      | hp_energy_p95    |               42 |             10 |      0.00355581 |   0.00166819  |                        2.13154  |  0.00165878  |   0.0108097  | 0.00145312  | 0.00186515 |                              0.928571 |  0.00186515 |                  36 |                   6 |                10 |                 0 |
| gyroscope      | hp_energy_median |               42 |             10 |      0.00143756 |   0.000886864 |                        1.62094  |  0.000695102 |   0.00222537 | 0.000704939 | 0.00102228 |                              0.916667 |  0.00102228 |                  35 |                   7 |                10 |                 0 |
| magnetic_field | hp_energy_rms    |               42 |             10 |      0.817596   |   0.876802    |                        0.932476 |  0.652182    |   1.18266    | 0.702303    | 1.04824    |                              0.559524 |  1.04824    |                   5 |                  37 |                10 |                 0 |
| magnetic_field | hp_energy_p95    |               42 |             10 |      1.41532    |   1.571       |                        0.900908 |  1.06775     |   2.5201     | 1.24565     | 1.88978    |                              0.559524 |  1.88978    |                   5 |                  37 |                10 |                 0 |


## Edge Artifact Check

| file                               | condition            | sensor         |   start_p95 |    mid_p95 |   end_p95 |   start_to_mid_p95_ratio |   end_to_mid_p95_ratio |
|:-----------------------------------|:---------------------|:---------------|------------:|-----------:|----------:|-------------------------:|-----------------------:|
| sensor-recording-1782135515933.csv | computer_operation_1 | accelerometer  |   0.283366  | 0.0355647  | 0.0317843 |                 7.96763  |               0.893705 |
| sensor-recording-1782135576828.csv | computer_operation_2 | accelerometer  |   0.0384006 | 0.0370899  | 0.0258401 |                 1.03534  |               0.696689 |
| sensor-recording-1782135676902.csv | idle_no_contact      | accelerometer  |   0.10192   | 0.0127151  | 0.0195762 |                 8.01566  |               1.5396   |
| sensor-recording-1782135515933.csv | computer_operation_1 | gyroscope      |   0.206809  | 0.00432244 | 0.0185419 |                47.8453   |               4.28967  |
| sensor-recording-1782135576828.csv | computer_operation_2 | gyroscope      |   0.0264484 | 0.00387189 | 0.023397  |                 6.83088  |               6.0428   |
| sensor-recording-1782135676902.csv | idle_no_contact      | gyroscope      |   0.0721147 | 0.00171477 | 0.0111396 |                42.0551   |               6.49628  |
| sensor-recording-1782135515933.csv | computer_operation_1 | magnetic_field |   2.43877   | 1.57707    | 1.51362   |                 1.54639  |               0.959769 |
| sensor-recording-1782135576828.csv | computer_operation_2 | magnetic_field |   1.42321   | 1.54081    | 1.00831   |                 0.923682 |               0.654403 |
| sensor-recording-1782135676902.csv | idle_no_contact      | magnetic_field |   1.23047   | 1.69029    | 1.23298   |                 0.727968 |               0.729451 |


## Artifacts

- `recording_summary.csv`
- `trimmed_sensor_metrics.csv`
- `window_features_2s.csv`
- `active_idle_window_separation.csv`
- `edge_artifact_metrics.csv`
- `trimmed_fft_peaks.csv`
- `window_energy_timeseries.png`
- `active_vs_idle_boxplots.png`
