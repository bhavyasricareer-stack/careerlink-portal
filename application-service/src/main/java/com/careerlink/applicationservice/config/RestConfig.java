package com.careerlink.applicationservice.config; import org.springframework.context.annotation.*; import org.springframework.web.client.RestTemplate; import org.springframework.cloud.client.loadbalancer.LoadBalanced;
@Configuration public class RestConfig {@Bean @LoadBalanced RestTemplate restTemplate(){return new RestTemplate();}}
