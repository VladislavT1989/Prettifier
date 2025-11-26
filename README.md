# Prettifier

This study project is a Java-based command line tool that can convert raw system-generated flight itineraries into a clean human-friendly output. This project also includ3es a CSV file with IATA & ICAO codes and input and output text files for testing.

The program performs several key tasks:

* Reads an input itinerary (text file).
* Looks up airport names using a CSV database (IATA & ICAO codes).
* Converts ISO8601 timestamps into human-readable format:
    * D(...) → 05 Apr 2007
    * T12(...) → 12:30PM (-02:00)
    * T24(...) → 12:30 (-02:00)
* Supports -h flag to show usage instructions.
* Validates:
    * input file existence
    * lookup CSV correctness
    * required arguments

## Installation & Usage

Clone the repository:
```bash
git clone https://github.com/<your-username>/Prettifier.git
cd Prettifier
```

Compile:
```bash
javac -d Build Prettifier.java
```

Run:
```bash
java -cp Build Prettifier ./input.txt ./output.txt ./airport-lookup.csv
```

Show usage instructions:
```bash
java -cp Build Prettifier -h
```

### Concepts learned/practised:
* String manipulation
* Command line arguments
* Navigating the file system
* Reading from files
* Writing to files
