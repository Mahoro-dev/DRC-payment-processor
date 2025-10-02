package com.comza.payer.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SubscriberHelper {


    private  int msisdnNationalFormatValidLength = 9;

    private  String msisdnNationalOperatorPrefix = "07";
    private  String msisdnLocalPrefix = "0";
    private  String countryCode = "250";

    private int paymentDeadlineDays = 7;
    private int advanceDA = 240;
    private int tempServiceClass = 46;
    private int defaultServiceClass = -1;
    private int responseCode = -1;
    private int dataAdvanceDA = 71;

    public SubscriberHelper(@Value("${acs.config.opco.countrycode}" ) String countryCode ,
                             @Value("${acs.config.opco.msisdnNationalFormatValidLength}" ) int msisdnNationalFormatValidLength ,
                             @Value("${acs.config.opco.msisdnLocalPrefix}" ) String msisdnLocalPrefix ,
                             @Value("${acs.config.opco.msisdnNationalOperatorPrefix}" ) String msisdnNationalOperatorPrefix
    ){
        this.countryCode = countryCode;
        this.msisdnNationalOperatorPrefix = msisdnNationalOperatorPrefix;
        this.msisdnNationalFormatValidLength = msisdnNationalFormatValidLength;
        this.msisdnLocalPrefix = msisdnLocalPrefix;


    }

    public  String getNationalFormat(String msisdn) {
        if (msisdn.matches("[+]" + countryCode + "[0-9]{" + msisdnNationalFormatValidLength + "}")) {
            return msisdn.substring(msisdn.length() - msisdnNationalFormatValidLength);
        } else if (msisdn.matches(countryCode + "[0-9]{" + msisdnNationalFormatValidLength + "}")) {
            return msisdn.substring(msisdn.length() - msisdnNationalFormatValidLength);
        } else if (msisdn.matches(msisdnLocalPrefix + "[0-9]{" + msisdnNationalFormatValidLength + "}")) {
            return msisdn.substring(msisdn.length() - msisdnNationalFormatValidLength);
        } else if (msisdn.matches("[0-9]{" + msisdnNationalFormatValidLength + "}")) {
            return msisdn;
        } else {
            return msisdn;
        }
    }

    public String getInternationalFormat(String msisdn) {
        return countryCode + getNationalFormat(msisdn);
    }


    public  String getLocalFormat(String msisdn) {
        return msisdnLocalPrefix + getNationalFormat(msisdn);
    }

}
