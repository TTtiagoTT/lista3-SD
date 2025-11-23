/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br;

/**
 *
 * @author tiago soucek e rafael kendy
 */
import br.SoapClient; 

public class Principal {

    public static void main(String[] args) {
        System.out.println("principal: envia mensagem para o servidor");

        
        
        String soapEndpointUrl = "https://www.dataaccess.com/webservicesserver/numberconversion.wso?WSDL";
        String soapAction = "http://www.dataaccess.com/webservicesserver/";

        
        
        SoapClient sc = new SoapClient();

        
        System.out.println("\n---requisicao-_____--");
        sc.callSoapWebService(soapEndpointUrl, soapAction);
        System.out.println("fim eba!!!!");
    }
}