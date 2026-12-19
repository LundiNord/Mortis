public class Main {
    public static void main(String[] args) {
        String s="Hello";
        if(s.substring(1,3).equals("el")){
            System.out.println("MARK1");
        }
        if(s.indexOf("l")==2){
            System.out.println("MARK2");
        }
        if(s.replace("l","L").equals("HeLLo")){
            System.out.println("MARK3");
        }
        if(s.compareTo("Help")<0){
            System.out.println("MARK4");
        }
        if("a,b".split(",").length==2){
            System.out.println("MARK5");
        }
        if(" x ".trim().length()==1){
            System.out.println("MARK6");
        }
        if(s.charAt(0)==72){
            System.out.println("MARK7");
        }
    }
}
