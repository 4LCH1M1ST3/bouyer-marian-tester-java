package com.parkit.parkingsystem.service;

import com.parkit.parkingsystem.constants.Fare;
import com.parkit.parkingsystem.model.Ticket;

public class FareCalculatorService {

    public void calculateFare(Ticket ticket, boolean discount){
        if( (ticket.getOutTime() == null) || (ticket.getOutTime().before(ticket.getInTime())) ){
            throw new IllegalArgumentException("Out time provided is incorrect:"+ticket.getOutTime().toString());
        }

        long inHour = ticket.getInTime().getTime();
        long outHour = ticket.getOutTime().getTime();

        //TODO: Some tests are failing here. Need to check if this logic is correct
        double duration = (((outHour - inHour)/3600000.0));
        switch (ticket.getParkingSpot().getParkingType()){
            case CAR: {
                if (duration < 0.50) {
                    ticket.setPrice(0);
                    break;
                }
                else if ((duration >= 0.50) && (discount)){
                		ticket.setPrice((duration-0.50) * Fare.CAR_RATE_PER_HOUR*0.95);
                		break;
                }
                else if ((duration >= 0.50) && (!discount)) {
                	    ticket.setPrice((duration-0.50) * Fare.CAR_RATE_PER_HOUR);
                    break;
                }
            }
            case BIKE: {
            		if (duration < 0.50) {
                    ticket.setPrice(0);
                    break;
            		}
            		else if ((duration >= 0.50) && (discount)) {
            			ticket.setPrice((duration-0.50) * Fare.BIKE_RATE_PER_HOUR*0.95);
            			break;
            		}
            		else if ((duration >= 0.50) && (!discount)) {
            			ticket.setPrice((duration-0.50) * Fare.BIKE_RATE_PER_HOUR);
            			break;
            		}
            }
            default: throw new IllegalArgumentException("Unkown Parking Type");
        }
    }
    public void calculateFare(Ticket ticket) {
        	calculateFare(ticket, false);
    }
}