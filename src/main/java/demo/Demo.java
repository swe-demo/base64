package demo;

import java.util.*;
import java.io.*;
import base64.Base64;

public class Demo {

    /** Demo entry point.
     *
     * @param args ignored
    */
    public static void main(final String[] args) {
        byte[] in = {124, -23, 45, 56, -127, 'a'};
        System.out.println(Arrays.toString(in));

        String s = Base64.getBase64(in);
        System.out.println(s);

        byte[] out = Base64.getBinary(s);
        System.out.println(Arrays.toString(out));
    }
}
