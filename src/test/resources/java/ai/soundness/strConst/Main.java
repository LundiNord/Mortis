public class Main {
    public static void main(String[] args) {
        String a="a"+"b";
        if(a=="ab"){
            System.out.println("MARK1");
        }
        String n=null;
        String s=n+"x";
        if(s.equals("nullx")){
            System.out.println("MARK2");
        }
        if(s.intern()=="nullx"){
            System.out.println("MARK3");
        }
    }
}
