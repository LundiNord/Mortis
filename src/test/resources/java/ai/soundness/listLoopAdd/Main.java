public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        for(int i=0;i<args.length;i++){
            l.add(i);
        }
        if(l.isEmpty()){
            System.out.println("MARK1");
        }
        if(l.size()==2){
            System.out.println("MARK2");
        }
        for(int x:l){
            System.out.println("MARK3");
        }
    }
}
