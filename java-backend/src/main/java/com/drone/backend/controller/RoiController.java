package com.drone.backend.controller;

import com.drone.backend.model.Dto.ROIRequest;
import com.drone.backend.model.Dto.ROIResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RoiController {

    @PostMapping("/calculate/roi")
    public ROIResponse calculateRoi(@RequestBody ROIRequest request) {
        double monthlyProfit = request.getMonthly_revenue() - request.getMonthly_cost();
        double yearlyProfit = monthlyProfit * 12;

        if (monthlyProfit <= 0 || request.getInitial_investment() <= 0) {
            return ROIResponse.builder()
                    .monthly_profit(monthlyProfit)
                    .yearly_profit(yearlyProfit)
                    .roi_percentage(0.0)
                    .break_even_months("∞")
                    .recommendation("Review operational costs to improve profitability.")
                    .build();
        }

        double roiPercentage = ((yearlyProfit - request.getInitial_investment()) / request.getInitial_investment()) * 100;
        double breakEvenMonths = request.getInitial_investment() / monthlyProfit;

        String recommendation = "Profitable operations with positive monthly cash flow.";

        return ROIResponse.builder()
                .monthly_profit(round(monthlyProfit, 2))
                .yearly_profit(round(yearlyProfit, 2))
                .roi_percentage(round(roiPercentage, 1))
                .break_even_months(round(breakEvenMonths, 1))
                .recommendation(recommendation)
                .build();
    }

    private double round(double value, int places) {
        double scale = Math.pow(10, places);
        return Math.round(value * scale) / scale;
    }
}
