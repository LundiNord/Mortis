public class Main {
    static String s;
    public static void main(String[] args) {
        if(args.length>0){
            s=args[0];
        }
        try{
            if(s.length()==1){
                System.out.println("MARK1");
            }
        }catch(NullPointerException e){
            System.out.println("MARK2");
        }
    }
}
