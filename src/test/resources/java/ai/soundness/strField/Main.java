public class Main {
    static String s;
    static String t="";
    public static void main(String[] args) {
        if(s==null){
            System.out.println("MARK1");
        }
        for(int i=0;i<args.length;i++){
            t+=args[i];
        }
        if(t.isEmpty()){
            System.out.println("MARK2");
        }
        if(t.equals("ab")){
            System.out.println("MARK3");
        }
    }
}
