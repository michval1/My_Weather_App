package utb.fai.weather.ui;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.widget.ImageView;
import android.widget.TextView;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import utb.fai.weather.R;
import utb.fai.weather.model.WeatherResponse;

public class WeatherDisplayHelper {

    private final TextView tvTemperature, tvHumidity, tvWindSpeed, tvPressure, tvMax, tvMin, tvSunInfo0, tvSunInfo1;
    private final ImageView ivWindDirection, ivSunInfo0 , ivSunInfo1;
    private final LineChart temperatureChart, precipitationChart;

    public WeatherDisplayHelper(
                                TextView tvTemperature,
                                TextView tvHumidity,
                                TextView tvWindSpeed,
                                ImageView ivWindDirection,
                                TextView tvPressure,
                                TextView tvMax,
                                TextView tvMin,
                                TextView tvSunInfo0,
                                TextView tvSunInfo1,
                                ImageView ivSunInfo0,
                                ImageView ivSunInfo1,
                                LineChart temperatureChart,
                                LineChart precipitationChart
    ){
        this.tvTemperature = tvTemperature;
        this.tvHumidity = tvHumidity;
        this.tvWindSpeed = tvWindSpeed;
        this.ivWindDirection = ivWindDirection;
        this.tvPressure = tvPressure;
        this.tvMax = tvMax;
        this.tvMin = tvMin;
        this.tvSunInfo0 = tvSunInfo0;
        this.tvSunInfo1 = tvSunInfo1;
        this.ivSunInfo0 = ivSunInfo0;
        this.ivSunInfo1 = ivSunInfo1;
        this.temperatureChart = temperatureChart;
        this.precipitationChart = precipitationChart;
    }

    public void displayWeather(WeatherResponse weather) {
        setCurrentConditions(weather);
        setTodaysForecast(weather);
        setHourlyForecast(weather);
        setPrecipitationForecast(weather);
    }



    private void setCurrentConditions(WeatherResponse weather) {
        tvTemperature.setText(String.format("%.1f°C", weather.getCurrent().getTemperature_2m()));
        tvHumidity.setText(String.format("%d%%", weather.getCurrent().getRelative_humidity_2m()));

        tvWindSpeed.setText(String.format("%.1f km/h", weather.getCurrent().getWind_speed_10m()));
        ivWindDirection.setRotation(weather.getCurrent().getWind_direction_10m());

        tvPressure.setText(String.format("%.1f hPa", weather.getCurrent().getSurface_pressure()));
    }

    private void setTodaysForecast(WeatherResponse weather) {
        tvMax.setText(String.format("%.1f°C", weather.getDaily().getTemperature_2m_max().get(0)));

        tvMin.setText(String.format("%.1f°C", weather.getDaily().getTemperature_2m_min().get(0)));

        String sunriseTime = weather.getDaily().getSunrise().get(0).split("T")[1];
        String sunsetTime = weather.getDaily().getSunset().get(0).split("T")[1];

        LocalTime currentTime = LocalTime.now();

        LocalTime sunrise = LocalTime.parse(sunriseTime);
        LocalTime sunset = LocalTime.parse(sunsetTime);

        if (currentTime.isAfter(sunrise) && currentTime.isBefore(sunset)) {
            tvSunInfo1.setText(sunsetTime);
            ivSunInfo1.setImageResource(R.drawable.ic_sunset);

            tvSunInfo0.setText(sunriseTime);
            ivSunInfo0.setImageResource(R.drawable.ic_sunrise);

        } else {
            tvSunInfo0.setText(sunsetTime);
            ivSunInfo0.setImageResource(R.drawable.ic_sunset);

            tvSunInfo1.setText(sunriseTime);
            ivSunInfo1.setImageResource(R.drawable.ic_sunrise);
        }
    }

    private void setHourlyForecast(WeatherResponse weather) {
        List<Entry> temperatureEntries = new ArrayList<>();
        List<String> timeLabels = new ArrayList<>();

        // Get current time in ISO format (similar to API format)
        String currentTime = new SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.getDefault()).format(new Date());

        int entryIndex = 0;
        // Prepare data - only future times
        for (int i = 0; i < weather.getHourly().getTime().size(); i++) {
            String timeStr = weather.getHourly().getTime().get(i);

            // Compare time strings (they're in ISO format so direct comparison works)
            if (timeStr.compareTo(currentTime) >= 0) {
                float temp = weather.getHourly().getTemperature_2m().get(i).floatValue();
                temperatureEntries.add(new Entry(entryIndex, temp));
                timeLabels.add(timeStr.substring(11, 16));
                entryIndex++;

                // Limit to 24 entries
                if (entryIndex >= 24) break;
            }
        }

        // Create dataset
        LineDataSet dataSet = new LineDataSet(temperatureEntries, "");

        // Style the line
        dataSet.setColor(Color.rgb(255, 87, 34));
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(Color.rgb(255, 87, 34));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setDrawFilled(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawHighlightIndicators(false);

        // VALUE SETTINGS
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(tvSunInfo1.getTextColors().getDefaultColor());
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format("%.1f°", value);
            }
        });

        LineData lineData = new LineData(dataSet);
        lineData.setDrawValues(true);
        temperatureChart.setData(lineData);

        // Configure X-axis - SHOW ALL TIME LABELS
        XAxis xAxis = temperatureChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawLabels(true);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(timeLabels.size(), true);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(timeLabels));
        xAxis.setTextColor(tvSunInfo1.getTextColors().getDefaultColor());
        xAxis.setTextSize(9f);
        xAxis.setAvoidFirstLastClipping(false);

        // Configure Y-axis
        YAxis leftAxis = temperatureChart.getAxisLeft();
        leftAxis.setDrawLabels(false);
        leftAxis.setDrawGridLines(false);
        leftAxis.setDrawAxisLine(false);

        YAxis rightAxis = temperatureChart.getAxisRight();
        rightAxis.setEnabled(false);

        // General chart styling
        temperatureChart.getDescription().setEnabled(false);
        temperatureChart.getLegend().setEnabled(false);
        temperatureChart.setDrawGridBackground(false);

        // DISABLE ALL INTERACTIONS
        temperatureChart.setTouchEnabled(false);
        temperatureChart.setDragEnabled(false);
        temperatureChart.setScaleEnabled(false);
        temperatureChart.setPinchZoom(false);
        temperatureChart.setDoubleTapToZoomEnabled(false);
        temperatureChart.setHighlightPerTapEnabled(false);
        temperatureChart.setHighlightPerDragEnabled(false);

        // Animate
        temperatureChart.animateX(800);
        temperatureChart.invalidate();
    }
    private void setPrecipitationForecast(WeatherResponse weather) {
        List<Entry> precipitationEntries = new ArrayList<>();
        List<String> timeLabels = new ArrayList<>();

        // Get current time in ISO format
        String currentTime = new SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.getDefault())
                .format(new Date());

        int entryIndex = 0;
        // Prepare data - only future times
        for (int i = 0; i < weather.getHourly().getTime().size(); i++) {
            String timeStr = weather.getHourly().getTime().get(i);

            // Compare time strings
            if (timeStr.compareTo(currentTime) >= 0) {
                // Combine rain, showers, and snowfall
                double rain = weather.getHourly().getRain().get(i);
                double showers = weather.getHourly().getShowers().get(i);
                double snowfall = weather.getHourly().getSnowfall().get(i);
                float totalPrecipitation = (float) (rain + showers + snowfall);

                precipitationEntries.add(new Entry(entryIndex, totalPrecipitation));
                timeLabels.add(timeStr.substring(11, 16));
                entryIndex++;

                // Limit to 24 entries
                if (entryIndex >= 24) break;
            }
        }

        // Create dataset
        LineDataSet dataSet = new LineDataSet(precipitationEntries, "");

        // Style the line - BLUE COLOR
        dataSet.setColor(Color.rgb(33, 150, 243)); // Blue color
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(Color.rgb(33, 150, 243));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setDrawFilled(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawHighlightIndicators(false);

        // VALUE SETTINGS
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(tvSunInfo1.getTextColors().getDefaultColor());
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format("%.1fmm", value);
            }
        });

        LineData lineData = new LineData(dataSet);
        lineData.setDrawValues(true);
        precipitationChart.setData(lineData);

        // Configure X-axis - SHOW ALL TIME LABELS
        XAxis xAxis = precipitationChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawLabels(true);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(timeLabels.size(), true);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(timeLabels));
        xAxis.setTextColor(tvSunInfo1.getTextColors().getDefaultColor());
        xAxis.setTextSize(9f);
        xAxis.setAvoidFirstLastClipping(false);

        // Configure Y-axis
        YAxis leftAxis = precipitationChart.getAxisLeft();
        leftAxis.setDrawLabels(false);
        leftAxis.setDrawGridLines(false);
        leftAxis.setDrawAxisLine(false);

        YAxis rightAxis = precipitationChart.getAxisRight();
        rightAxis.setEnabled(false);

        // General chart styling
        precipitationChart.getDescription().setEnabled(false);
        precipitationChart.getLegend().setEnabled(false);
        precipitationChart.setDrawGridBackground(false);

        // DISABLE ALL INTERACTIONS
        precipitationChart.setTouchEnabled(false);
        precipitationChart.setDragEnabled(false);
        precipitationChart.setScaleEnabled(false);
        precipitationChart.setPinchZoom(false);
        precipitationChart.setDoubleTapToZoomEnabled(false);
        precipitationChart.setHighlightPerTapEnabled(false);
        precipitationChart.setHighlightPerDragEnabled(false);

        // Animate
        precipitationChart.animateX(800);
        precipitationChart.invalidate();
    }
}