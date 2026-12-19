public class Main {
    public static void main(String[] args) {
        String s="b";
        if(args.length>0){
            s=args[0];
        }
        switch(s){
            case "a"->{
                System.out.println("MARK1");
            }
            case "b"->{
                System.out.println("MARK2");
            }
            default->{
                System.out.println("MARK3");
            }
        }
    }
}
