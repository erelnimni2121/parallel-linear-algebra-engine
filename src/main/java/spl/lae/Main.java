package spl.lae;
import java.io.IOException;
import java.text.ParseException;

import parser.*;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length != 3)
            throw new IllegalArgumentException("Expected 3 arguments" + args.length);
        InputParser inputParser = new InputParser();
        try {
            ComputationNode root = inputParser.parse(args[1]);
            LinearAlgebraEngine lae = new LinearAlgebraEngine(Integer.parseInt(args[0]));
            ComputationNode res = lae.run(root);
            OutputWriter.write(res.getMatrix(),args[2]);
        }
        catch (Exception e){
            String msg = "";
            if (e.getCause() != null)
                msg = e.getCause().getMessage();
            else
                msg = e.getMessage();
            OutputWriter.write(msg ,args[2]);
        }
    }
}