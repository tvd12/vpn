mvn -pl . clean install & ^
mvn -pl vpn-sdk clean install & ^
mvn -pl vpn-admin-plugin clean install -Pexport,\!test & ^
ezy.bat package & ^
ezy.bat export
