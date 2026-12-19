public class Main {
    public static void main(String[] args) {
        int bad=0;
        for(int i=0;i<args.length;i++){
            try{
                Integer.parseInt(args[i]);
            }catch(NumberFormatException e){
                bad++;
            }
        }
        if(bad==0){
            System.out.println("MARK1");
        }
        if(bad==1){
            System.out.println("MARK2");
        }
    }
}
