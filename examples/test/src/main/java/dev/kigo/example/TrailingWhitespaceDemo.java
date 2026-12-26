package dev.kigo.example;

import java.util.List;

public class TrailingWhitespaceDemo {
    // Four spaces    
    // Two tabs		
    // Mixed whitespace 	 	 
    // Non-breaking and ideographic spaces 　
    // The following line contains only whitespace
    	    
    public static void main(String[] args) {
        var words = List.of("Java", "Eclipse");    
        var sizes = words.stream()  	
                .map(String::length)
                .toList();
        System.out.println(sizes);
    }
}
