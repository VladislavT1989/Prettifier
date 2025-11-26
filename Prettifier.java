import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Collectors;
import java.io.*;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class Prettifier {
    public static void main(String[] args) {
        
        //FILE VALIDATION
        // -h flag to display usage instructions
        // args.length == 1 in order to avoid ArrayIndexOutOfBoundsException
        if (args.length == 1 && args[0].equals("-h")) {
            usageInstructions();
            System.exit(0); //Normal termination/Success
            } 
            //The following ELSE IF is to make sure the 3 main arguments are passed:
            else if (args.length != 3) {
                //Yellow Bold Text for warning messages
                System.out.println("\u001B[1;33m[WARNING!]Incorrect argument. \nPlease type -h to display usage instructions.\u001B[0m"); 
                System.exit(1); //Abnormal termination/Error
            } 

        //  Implementation of the File Class
        //  File Class is used to define the files that will be used
        File input = Path.of(args[0]).toFile();
        File output = Path.of(args[1]).toFile();
        File airportCSV = Path.of(args[2]).toFile();

        validateFiles(input, airportCSV);

        //Read each files into a List of lines
        //If empty or unreadable, print a warning or error
        List<String> inputLines = readFileLines(input, "Input File");
        List<String> csvLines = readFileLines(airportCSV, "Airport Lookup");

        //Parse CSV Header
        Map<String, Integer> columnMap = getColumnIndices(csvLines.get(0));
        if(!checkRequiredHeaders(columnMap)) {
            System.exit(1);
        }

        //Build aiport lookup maps
        Map<String, Airport> iataMap = new HashMap<>();
        Map<String, Airport> icaoMap = new HashMap<>();

        for (int i = 1; i < csvLines.size(); i++) {
            //The regex below splits by commas, but ignores commas inside double quotes
            String[] fields = csvLines.get(i).split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
            

            //Check for malformed rows
             if (fields.length < columnMap.size()) {
                System.out.println("\u001B[1;33m[WARNING] Skipping line " + (i + 1) + ": Too few fields\u001B[0m");
                continue;
            }

            String name = safeField(fields, columnMap, "name");
            String iso = safeField(fields, columnMap, "iso_country");
            String city = safeField(fields, columnMap, "municipality");
            String icao = safeField(fields, columnMap, "icao_code");
            String iata = safeField(fields, columnMap, "iata_code");
            String coordinates = safeField(fields, columnMap, "coordinates");
            
            // Skip rows missing critical fields
            if (name.isEmpty() || coordinates.isEmpty() || (iata.isEmpty() && icao.isEmpty())) {
                System.out.printf("\u001B[1;33m[WARNING] Skipping line %d: Missing essential field(s) — name='%s', iata='%s', icao='%s', coordinates='%s'\u001B[0m\n", i + 1, name, iata, icao, coordinates);
                continue;
            }

            Airport airport = new Airport(name, iso, city, icao, iata, coordinates);

            if(!iata.isEmpty()) iataMap.put(iata, airport);
            if(!icao.isEmpty()) icaoMap.put(icao, airport);
        }
        
        
        List<String> transformedLines = transformLines(inputLines, iataMap, icaoMap);

        writeOutput(output, transformedLines);
    }
    
    //Itinerary Usage Instructions Method
    public static void usageInstructions() {
        //Light blue text for information
        System.out.println("\u001B[36mITINERARY USAGE:");
        System.out.println("To compile:");
        System.out.println("javac -d Build Prettifier.java");
        System.out.println("To run:");
        System.out.println("Type \"java -cp Build Prettifier <input file> <output file> <airport lookup file>\"");
        System.out.println("EXAMPLE: ");        
        System.out.println("$ java -cp Build Prettifier ./input.txt ./output.txt ./airport-lookup.csv\u001B[0m"); 
    }

    //Functional Method getColumnIndices
    //Returns a Map<String, Integer> where it maps each column name to its index
    public static Map<String, Integer> getColumnIndices(String headerLine) {
        String[] header = headerLine.split(",", -1); //-1 keeps empty fields after the last comma instead of ignoring them
        return IntStream.range(0, header.length) //Creates an index stream from 0 to the number of columns
            .boxed() //Converts primitive int to Integer
            .collect(
                Collectors.toMap( //Maps column name to Key and Index to Value
                    i -> header[i].trim().toLowerCase(), //Normalise column names
                    i -> i,
                    (existing, replacement) -> replacement //Ignore duplicates
                ) 
            );
    }

    // Safely fetch a field from a row using columnMap
    private static String safeField(String[] fields, Map<String, Integer> columnMap, String columnName) {
    Integer idx = columnMap.get(columnName.toLowerCase());
    if (idx == null || idx < 0 || idx >= fields.length) return "";
    String value = fields[idx];
    return cleanQuotes(value);
   
}

    //In case of cities that have a comma in the title (Like "Sta Cruz de la Palma, La Palma Island"). Otherwise, they may get printed with quotation marks in output
    private static String cleanQuotes(String field) {
        field = field.trim();
        if (field.startsWith("\"") && field.endsWith("\"") && field.length() > 1) {
            return field.substring(1, field.length() -1);
        }
        return field;
    }   

    //Functional Method checkRequiredHeaders
    //Ensures all required headers are present in the CSV Header Row
    public static boolean checkRequiredHeaders(Map<String, Integer> columnMap) {
        //Defining required headers
        List<String> requiredHeaders = List.of(
            "name", 
            "iso_country", 
            "municipality", 
            "icao_code", 
            "iata_code", 
            "coordinates");

        //Stream used to filter out the missing headers
        List<String> missing = requiredHeaders.stream()
            .filter(header -> !columnMap.containsKey(header))
            .toList();

        //Error in case a header is missing
        if(!missing.isEmpty()) {
            // System.out.println("\u001B[1;31m[ERROR] Missing required column(s): " + String.join(", ", missing) + "\u001B[0m");
            System.out.println("\u001B[1;31m[ERROR] Airport lookup malformed!\u001B[0m");
            return false;
        }
        return true;
    }

    //Error Handling Method
    //validateFiles
    public static void validateFiles(File input, File airportCSV) {
        if (!input.exists()) {
            //Red Bold Text for error messages
            System.out.println("\u001B[1;31m[ERROR] Input File not found!\u001B[0m"); 
            System.exit(1); //Abnormal termination/Error
        }
        if (!airportCSV.exists()) {
            //Red Bold Text for error messages
            System.out.println("\u001B[1;31m[ERROR] Airport Lookup file not found! \u001B[0m"); 
            System.exit(1); //Abnormal termination/Error
        }
    }

    //Read lines from a File
    public static List<String> readFileLines(File file, String label) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            boolean isEmpty = true;
            while ((line = reader.readLine()) != null) {
                isEmpty = false;
                lines.add(line);
            }
            if (isEmpty) {
                System.out.println("\u001B[1;33m[WARNING] " + label + " is empty!\u001B[0m");
                System.exit(1);
            }
        } catch (IOException e) {
            System.out.println("\u001B[1;31m[ERROR] Could not read " + label + ": " + e.getMessage() + "\u001B[0m");
            System.exit(1);
        }
        return lines;
    }
    
    //Write output to file
    public static void writeOutput(File output, List<String> lines) {
        try(BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("\u001B[1;31m[ERROR] Failed to write to output file: " + e.getMessage() + "\u001B[0m");
            System.exit(1);
        }
    }

    //AIRPORT CLASS
    public static class Airport {
        String name;
        String isoCountry;
        String municipality;
        String icao;
        String iata;
        String coordinates;

        public Airport(String name, String isoCountry, String municipality, String icao, String iata, String coordinates) {
            this.name = name;
            this.isoCountry = isoCountry;
            this.municipality = municipality;
            this.icao = icao;
            this.iata = iata;
            this.coordinates = coordinates;
        } 
    }

    public static List<String> transformLines(
        List<String> inputLines,
        Map<String, Airport> iataMap,
        Map<String, Airport> icaoMap
    ) {
        List<String> result = new ArrayList<>();

        for (String line : inputLines) {
            String modified = line;

            // Remove escape sequences like \r, \v, \f written as literals
            modified = removeLiteralEscapes(modified);

            //Replace *#XXX with city name
            modified = replaceCityCode(modified, iataMap, icaoMap);

            // Replace #XXX or ##XXXX with airport name
            modified = replaceAirportCodes(modified, iataMap, icaoMap);

            // Replace dates and times (D(), T12(), T24())
            modified = replaceDateAndTime(modified);

            // Normalize whitespace
            modified = normalizeWhiteSpace(modified);

            result.add(modified);
        } 

        return removeExtraBlankLines(result);
    }

    //replaceCityCode Implementation
    public static String replaceCityCode(String line, Map<String, Airport> iataMap, Map<String, Airport> icaoMap) {
        //Match "*#XXX" (IATA) or "*#XXXX" (ICAO) in the line
        //Look up the code in the appropriate map
        //Replace the whole match with the city/municipality
        //If the code doesn't exist, leave it unchanged

        Pattern pattern = Pattern.compile("\\*#([A-Z]{3,4})");
        Matcher matcher = pattern.matcher(line);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String code = matcher.group(1);
            Airport airport = (code.length() == 3) ? iataMap.get(code) : icaoMap.get(code);
            String replacement = (airport != null) ? airport.municipality : matcher.group(0);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    //replaceAirportCodes Implementation
    public static String replaceAirportCodes (String line, Map<String, Airport> iataMap, Map<String, Airport> icaoMap) {
        /*Match 3-letter (#XXX) or 4-letter (##XXXX) airport codes
        (##([A-Z]{4})) == Group 1 (entire ICAO match), Group 2 (the 4-letter code)
        (#([A-Z]{3})(?![A-Z])) == Group 3 (entire IATA match), Group 4 (the 3-letter code)*/
        Pattern pattern = Pattern.compile("(##([A-Z]{4}))|(#([A-Z]{3})(?![A-Z]))");
        

        Matcher matcher = pattern.matcher(line);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String fullMatch = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);  //Fully matched string
            String code = matcher.group(2) != null ? matcher.group(2) : matcher.group(4);       //Extracted code
            Airport airport = (code.length() == 3) ? iataMap.get(code) : icaoMap.get(code);
            String replacement = (airport != null) ? airport.name : fullMatch;
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
    }
        matcher.appendTail(sb);
        return sb.toString();
    }


    public static String replaceDateAndTime (String line) {
        Pattern pattern = Pattern.compile("(D|T12|T24)\\(([^)]+)\\)");
        Matcher matcher = pattern.matcher(line);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String type = matcher.group(1); //D, T12 or T24
            String dateTimeStr = matcher.group(2); //ISO String

            try {
                OffsetDateTime dt = OffsetDateTime.parse(dateTimeStr);

                String formatted;
                formatted = switch (type) {
                    case "D" -> dt.format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
                    case "T12" -> dt.format(DateTimeFormatter.ofPattern("h:mma")).toUpperCase() + " (" + formatOffset(dt) + ")";
                    case "T24" -> dt.format(DateTimeFormatter.ofPattern("HH:mm")) + " (" + formatOffset(dt) + ")";
                    default -> matcher.group(0);
                }; 
                //Leave unchanged
                matcher.appendReplacement(result, Matcher.quoteReplacement(formatted));
            } catch (Exception e) {
                //Leave unchanged on failure
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(result);
        return result.toString();

    }

    //For formatting the Zulu Time
    private static String formatOffset(OffsetDateTime dt) {
        ZoneOffset offset = dt.getOffset();
        return offset.equals(ZoneOffset.UTC) ? "+00:00" : offset.toString();
    }

    public static String normalizeWhiteSpace (String line) {
        // Remove all ASCII control characters (0x00–0x1F) except newline
        line = line.replaceAll("[\\x00-\\x1F&&[^\\n]]", "");
        return Arrays.stream(line.trim().split("\\s+"))
                        .collect(Collectors.joining(" "));
    }

    public static String removeLiteralEscapes(String line) {
        // Remove visible escape sequences written as \r, \v, \f
        return line.replaceAll("\\\\[rvf]", "");
    }

    public static List<String> removeExtraBlankLines(List<String> lines) {
        List<String> result = new ArrayList<>();
        boolean previousLineWasBlank = false;

        for (String line : lines) {
            if (line.trim().isEmpty()) {
                if(!previousLineWasBlank) {
                    result.add(""); //Keep the first blank line
                    previousLineWasBlank = true;
                }
                //Else skip this line (consecutive blank)
            } else {
                result.add(line);
                previousLineWasBlank = false;
            }
        }
        return result;
    }
}